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
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import java.util.concurrent.ConcurrentLinkedQueue
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.SqlExpressionBuilder.inList
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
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

    private companion object { const val MAX_WORKERS = 4 }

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
                    processAutoBookingQueue(::tryAutoBook)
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

    internal suspend fun processAutoBookingQueue(attempt: suspend (Long, Long) -> Unit) {
        val queue = newSuspendedTransaction {
            BookingEntity.select(BookingEntity.userId, BookingEntity.timeSlotId)
                .orderBy(BookingEntity.id)
                .map { it[BookingEntity.userId] to it[BookingEntity.timeSlotId] }
        }
        // Keep one user's refreshes serial. Await every worker before starting another cycle.
        val users = ConcurrentLinkedQueue(queue.distinct().groupBy { it.first }.values)
        logger.info("Auto-booking cycle entries={} users={}", queue.size, users.size)
        coroutineScope {
            repeat(minOf(MAX_WORKERS, users.size)) {
                launch {
                    while (isActive) {
                        val bookings = users.poll() ?: break
                        for ((user, slot) in bookings) {
                            currentCoroutineContext().ensureActive()
                            try {
                                logger.info("Auto-booking check user={} slot={}", user, slot)
                                attempt(user, slot)
                            } catch (e: Exception) {
                                // A local timeout must not abandon the rest of the queue.
                                currentCoroutineContext().ensureActive()
                                logger.error("Auto-booking error user={} slot={} type={}", user, slot, e.javaClass.simpleName)
                            }
                        }
                    }
                }
            }
        }
    }

    private suspend fun tryAutoBook(userChatId: Long, timeSlotId: Long) {
        val context = "user=$userChatId slot=$timeSlotId"
        val timeSlot = cacheProvider.getById(timeSlotId) ?: run {
            logger.info("Auto-booking skipped $context reason=slot_missing")
            return
        }
        val userState = newSuspendedTransaction {
            // A user may have cancelled while waiting for a worker.
            val queued = BookingEntity.selectAll().where {
                (BookingEntity.userId eq userChatId) and (BookingEntity.timeSlotId eq timeSlotId)
            }.limit(1).any()
            if (!queued) {
                logger.info("Auto-booking skipped $context reason=removed")
                return@newSuspendedTransaction null
            }
            UserStateEntity.selectAll().where { UserStateEntity.userId eq userChatId }
                .firstOrNull()?.toUserState()
                .also { if (it == null) logger.warn("Auto-booking skipped $context reason=user_missing") }
        } ?: return

        val session = authService.validateSession(true, userState, userChatId).getOrElse {
            currentCoroutineContext().ensureActive()
            logger.warn("Auto-booking skipped $context reason=session_failed type=${it.javaClass.simpleName}")
            return
        }
        logger.info("Auto-booking attempt $context")
        bookService.tryBook(true, userState.copy(userSession = session), userChatId, timeSlotId).getOrElse {
            currentCoroutineContext().ensureActive()
            logger.warn("Auto-booking failed $context type=${it.javaClass.simpleName}")
            return
        }
        logger.info("Auto-booking confirmed $context")
        removeFromQueue(userChatId, timeSlotId)
        val message = "Запись подтверждена! \n$timeSlot"
        bot.sendMessage(chatId = ChatId.fromId(userChatId), text = message, parseMode = ParseMode.MARKDOWN)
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
                .select(BookingEntity.id, BookingEntity.timeSlotId)
                .mapNotNull { row ->
                    val slotId = row[BookingEntity.timeSlotId]
                    val slot = cacheProvider.getById(slotId)

                    if (slot == null || ZonedDateTime.parse(slot.date).isBefore(now)) {
                        val reason = if (slot == null) "slot_missing" else "expired"
                        logger.info("Auto-booking cleanup slot={} reason={}", slotId, reason)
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