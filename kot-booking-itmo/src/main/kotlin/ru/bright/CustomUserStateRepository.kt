package ru.bright

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withTimeout
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.upsert
import org.slf4j.Logger
import org.slf4j.LoggerFactory
import ru.bright.db.UserStateEntity
import ru.bright.db.UserStateEntity.toUserState
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.security.TokenEncryption
import ru.bright.service.auth.UserStateRepository


class CustomUserStateRepository : UserStateRepository<UserSession> {

    private val logger: Logger = LoggerFactory.getLogger(CustomUserStateRepository::class.java)

    override suspend fun find(userChatId: Long): UserState<UserSession>? {
        return try {
            withTimeout(5000) {
                newSuspendedTransaction(Dispatchers.IO) {
                    UserStateEntity.selectAll()
                        .where { UserStateEntity.userId eq userChatId }
                        .firstOrNull()
                        ?.toUserState()
                }
            }
        } catch (e: TimeoutCancellationException) {
            logger.error("Timeout finding user state for chatId: $userChatId")
            null
        } catch (e: Exception) {
            logger.error("Error finding user state for chatId: $userChatId", e)
            null
        }
    }

    override suspend fun save(userChatId: Long, state: UserState<UserSession>) {
        try {
            withTimeout(5000) {
                val encryptedState = state.userSession?.let { session ->
                    state.copy(
                        userSession = session.copy(
                            accessToken = TokenEncryption.encrypt(session.accessToken),
                            refreshToken = TokenEncryption.encrypt(session.refreshToken)
                        )
                    )
                } ?: state
                
                newSuspendedTransaction(Dispatchers.IO) {
                    UserStateEntity.upsert(UserStateEntity.userId) {
                        it[userId] = userChatId
                        it[stateJson] = json.encodeToString(
                            serializer = UserState.serializer(UserSession.serializer()),
                            value = encryptedState
                        )
                        it[lastActivity] = System.currentTimeMillis()
                    }
                }
            }
            logger.debug("User state saved for chatId: $userChatId")
        } catch (e: TimeoutCancellationException) {
            logger.error("Timeout saving user state for chatId: $userChatId")
        } catch (e: Exception) {
            logger.error("Error saving user state for chatId: $userChatId", e)
        }
    }
}