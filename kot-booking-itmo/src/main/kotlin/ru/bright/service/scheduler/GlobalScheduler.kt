package ru.bright.service.scheduler

import BookingEntity
import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.ParseMode
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.HttpHeaders.Authorization
import io.ktor.http.isSuccess
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.slf4j.LoggerFactory
import ru.bright.db.UserStateEntity
import ru.bright.db.UserStateEntity.toUserState
import ru.bright.model.Building
import ru.bright.model.ScheduleResponse
import ru.bright.model.TimeSlot
import ru.bright.service.ClientFactory
import ru.bright.service.ItmoAuthService
import ru.bright.service.ItmoBookService
import ru.bright.service.provider.CacheProvider
import ru.bright.service.provider.ServiceTokenProvider
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

class GlobalScheduler(private val cacheProvider: CacheProvider,
                      private val clientFactory: ClientFactory,
                      private val tokenProvider: ServiceTokenProvider,
                      private val bookService: ItmoBookService,
                      private val authService: ItmoAuthService
) {

    private val logger = LoggerFactory.getLogger(GlobalScheduler::class.java)
    
    private var _bot: Bot? = null
    var bot: Bot
        get() = _bot ?: throw IllegalStateException("Bot not initialized. Call setBot() first.")
        set(value) { _bot = value }
    
    private val exceptionHandler = CoroutineExceptionHandler { _, exception ->
        logger.error("Uncaught exception in scheduler", exception)
    }
    
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob() + exceptionHandler)

    fun start() {
        logger.info("Starting GlobalScheduler")
        scope.launch {
            while (isActive) {
                try {
                    if (updateGlobalSchedule()) {
                        cleanupExpiredBookings()
                    }
                    processAutoBookingQueue()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    logger.error("Error in scheduler loop", e)
                }
                delay(45_000)
            }
        }
    }

    fun stop() {
        logger.info("Stopping GlobalScheduler")
        scope.cancel()
    }

    internal suspend fun updateGlobalSchedule(): Boolean {
        logger.info("Starting global schedule update")

        val token = tokenProvider.getValidToken()
        if (token == null) {
            logger.error("No valid token available!")
            return false
        }

        val slots = try {
            loadAllSlots(token)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            logger.error("Failed to load schedule, keeping cached slots", e)
            return false
        }

        cacheProvider.update(slots)
        logger.info("Updated schedule cache with ${slots.size} slots")
        return true
    }

    private suspend fun processAutoBookingQueue() {
        val queue = newSuspendedTransaction {
            BookingEntity
                .select(BookingEntity.userId, BookingEntity.timeSlotId)
                .limit(30)
                .map { it[BookingEntity.userId] to it[BookingEntity.timeSlotId] }
        }

        val chunks = queue.chunked(10)
        for (chunk in chunks) {
            for (pair in chunk) {
                val (userChatId, timeSlotId) = pair

                 scope.launch {
                     tryAutoBook(userChatId, timeSlotId)
                 }
            }

            delay(100)
        }
    }
    private suspend fun tryAutoBook(userChatId: Long, timeSlotId: Long) {
        val timeSlot = cacheProvider.getById(timeSlotId.toLong()) ?: run {
            return
        }
        val userState = newSuspendedTransaction {
            UserStateEntity
                .select { UserStateEntity.userId eq userChatId }
                .firstOrNull()
                ?.toUserState()
        } ?: run {
         //   removeFromQueue(userChatId, timeSlotId)
            return
        }

        val validatedSession = authService.validateSession(true, userState, userChatId).getOrElse {
            return
        }
        val updatedUserState = userState.copy(userSession = validatedSession)
        bookService.tryBook(isAutomatic = true, updatedUserState, userChatId, timeSlotId).onSuccess {
            removeFromQueue(userChatId, timeSlotId)
            val message = "Запись подтверждена! \n$timeSlot"
            bot.sendMessage(chatId =  ChatId.fromId(userChatId), text = message, parseMode = ParseMode.MARKDOWN)
        }.onFailure {
            logger.warn("Booking failed: ${it.message}")
        }
    }

    private suspend fun removeFromQueue(userChatId: Long, timeSlotId: Long) {
        newSuspendedTransaction {
            BookingEntity.deleteWhere {
                (BookingEntity.userId eq userChatId) and (BookingEntity.timeSlotId eq timeSlotId)
            }
        }
    }

    private suspend fun loadAllSlots(token: String): List<TimeSlot> {
        val today = LocalDate.now()
        val startDate = today.format(DateTimeFormatter.ISO_DATE)
        val endDate = today.plusWeeks(2).format(DateTimeFormatter.ISO_DATE)
        val client = clientFactory.getSingle()

        return Building.entries.flatMap { building ->
            val response = client.get("https://my.itmo.ru/api/sport/sign/schedule") {
                parameter("building_id", building.id)
                parameter("date_start", startDate)
                parameter("date_end", endDate)
                header(Authorization, "Bearer $token")
            }
            check(response.status.isSuccess()) {
                "Schedule request for building ${building.id} returned HTTP ${response.status}"
            }

            val schedule = response.body<ScheduleResponse>()
            check(schedule.errorCode == 0) {
                "ITMO schedule error ${schedule.errorCode} for building ${building.id}: ${schedule.errorMessage.orEmpty()}"
            }

            val days = checkNotNull(schedule.result) {
                "ITMO schedule response for building ${building.id} has no result"
            }
            days.flatMap { day -> day.lessons.orEmpty() }
        }
    }

    private suspend fun cleanupExpiredBookings() {
        val now = ZonedDateTime.now()

        if (cacheProvider.getAll().isEmpty()) {
            logger.warn("Cache is empty, skipping cleanup")
            return
        }

        val toDelete = newSuspendedTransaction {
            BookingEntity
                .slice(BookingEntity.id, BookingEntity.timeSlotId)
                .selectAll()
                .mapNotNull { row ->
                    val slotId = row[BookingEntity.timeSlotId]
                    val slot = cacheProvider.getById(slotId)

                    if (slot == null || ZonedDateTime.parse(slot.date).isBefore(now)) {
                        row[BookingEntity.id]
                    } else {
                        null
                    }
                }
        }

        if (toDelete.isNotEmpty()) {
            newSuspendedTransaction {
                BookingEntity.deleteWhere {
                    BookingEntity.id inList toDelete
                }
            }
            logger.info("Cleaned up ${toDelete.size} expired bookings")
        }
    }
}