package ru.bright.service.scheduler

import BookingEntity
import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.ParseMode
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.HttpHeaders.Authorization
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
                    updateGlobalSchedule()
                    cleanupExpiredBookings()
                    processAutoBookingQueue()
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

    private suspend fun updateGlobalSchedule() {
        logger.info("Starting global schedule update")

        val token = tokenProvider.getValidToken()
        if (token == null) {
            logger.error("No valid token available!")
            return
        }

        loadAllSlots(token).onSuccess { slots ->
            logger.info("Loaded ${slots.size} slots, updating cache")
            cacheProvider.update(slots)
            logger.info("Cache updated successfully")
        }.onFailure { error ->
            logger.error("Failed to load slots", error)
        }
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

    private suspend fun loadAllSlots(token: String): Result<List<TimeSlot>> {
        return try {
            val dateFormatter = DateTimeFormatter.ISO_DATE
            val startDate = LocalDate.now()
            val endDate = startDate.plusWeeks(2)
            val allCollectedSlots = mutableListOf<TimeSlot>()
            val client = clientFactory.getSingle()
            Building.entries.forEach { building ->
                try {
                    val response = client.get("https://my.itmo.ru/api/sport/sign/schedule") {
                        parameter("building_id", building.id)
                        parameter("date_start", startDate.format(dateFormatter))
                        parameter("date_end", endDate.format(dateFormatter))
                        header(Authorization, "Bearer $token")
                    }.body<ScheduleResponse>()

                    val days = response.result ?: emptyList()
                    val slots = days.mapNotNull { it.lessons }.flatten()

                    allCollectedSlots.addAll(slots)
                } catch (e: Exception) {
                    logger.warn("Error loading building ${building.id}", e)
                }
            }
            logger.debug("Loaded ${allCollectedSlots.size} time slots")
            Result.success(allCollectedSlots)
        } catch (e: Exception) {
            logger.error("Error loading all slots", e)
            Result.failure(e)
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