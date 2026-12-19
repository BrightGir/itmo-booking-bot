package ru.bright.service

import BookingEntity
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.http.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.coroutines.withTimeout
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.and
import org.jetbrains.exposed.sql.deleteWhere
import org.jetbrains.exposed.sql.insert
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.slf4j.LoggerFactory
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.service.exceptions.SlotNotFoundException
import ru.bright.service.provider.CacheProvider

@Serializable
data class ItmoResponse(
    @SerialName("error_code") val errorCode: Int,
    @SerialName("error_message") val errorMessage: String? = null
)

class ItmoBookService (
    private val clientFactory: ClientFactory,
    private val authService: ItmoAuthService,
    private val cacheProvider: CacheProvider
) : BookService<UserSession> {

    private val logger = LoggerFactory.getLogger(ItmoBookService::class.java)
    private val bookingUrl = "https://my.itmo.ru/api/sport/sign/schedule/lessons"

    override suspend fun book(userState: UserState<UserSession>, userChatId: Long, dataId: Long): Result<String> {
        return tryBook(false, userState, userChatId, dataId)
    }

    suspend fun tryBook(isAutomatic: Boolean,
                        userState: UserState<UserSession>,
                        userChatId: Long,
                        dataId: Long): Result<String>
    {
        val result: Result<String> = try {
            val actualSession = authService.validateSession(true, userState, userChatId).getOrElse { error ->
                return Result.failure(error)
            }
            cacheProvider.getById(dataId.toLong())
                ?: return Result.failure<String>(SlotNotFoundException("Информация о занятии $dataId не найдена.."))

            val client = clientFactory.getSingle()
            val response: ItmoResponse =
                client.post(bookingUrl) {
                    header(HttpHeaders.Authorization, "Bearer ${actualSession.accessToken}")
                    contentType(ContentType.Application.Json)
                    setBody(listOf(dataId))
                }.body()


            val isSuccess = response.errorCode == 0

            val isNoSeatsError = response.errorCode == 137 &&
                    (response.errorMessage?.lowercase()?.contains("нет свободных мест") == true)

            if(isSuccess) {
                return Result.success("Успешная запись!")
            }

            if (!isAutomatic && isNoSeatsError) {
                val result = withTimeout(5000) {
                    newSuspendedTransaction {
                        val existingCount = BookingEntity.select { BookingEntity.userId eq userChatId }.count()
                        if (existingCount >= 20) {
                            return@newSuspendedTransaction Result.failure<String>(
                                Exception("Превышен лимит записей в очереди (макс. 20)")
                            )
                        }
                        
                        val exists = BookingEntity.select {
                            (BookingEntity.userId eq userChatId) and (BookingEntity.timeSlotId eq dataId)
                        }.count() > 0

                        if (!exists) {
                            BookingEntity.insert {
                                it[userId] = userChatId
                                it[timeSlotId] = dataId
                            }
                            return@newSuspendedTransaction Result.success("Мест нет. Добавлено в очередь авто-записи (${existingCount + 1}/20).")
                        } else {
                            return@newSuspendedTransaction Result.success("Запись уже в очереди.")
                        }
                    }
                }
                result
            } else {
                if (isAutomatic) {
                    logger.info("ITMO rejection user={} slot={} code={} noSeats={}",
                        userChatId, dataId, response.errorCode, isNoSeatsError)
                }
                val errorText = response.errorMessage ?: "Код ошибки: ${response.errorCode}"
                return Result.failure(Exception(errorText))
            }
        } catch (e: Exception) {
            logger.error("Error booking slot $dataId for user $userChatId", e)
            Result.failure(e)
        }
        return result
    }

    override suspend fun deleteBook(userState: UserState<UserSession>, userChatId: Long, dataId: Long): Result<String> {
        val actualSession = authService.validateSession(true, userState, userChatId).getOrElse { error ->
            return Result.failure(error)
        }
        val booking = withTimeout(5000) {
            newSuspendedTransaction {
                BookingEntity
                    .deleteWhere { (BookingEntity.timeSlotId eq dataId.toLong()) and (BookingEntity.userId eq userChatId) }
            }
        }
        if(booking == 0) return Result.failure<String>(IllegalStateException("Занятие $dataId не найдено в ваших записях.."))
        return Result.success("Бронирование $dataId успешно отменено")
    }
}