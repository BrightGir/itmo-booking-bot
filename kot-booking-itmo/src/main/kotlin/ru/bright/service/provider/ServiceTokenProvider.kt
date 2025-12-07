package ru.bright.service.provider

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.slf4j.LoggerFactory
import ru.bright.db.UserStateEntity
import ru.bright.db.UserStateEntity.toUserState
import ru.bright.db.UserStateEntity.userId
import ru.bright.service.ItmoAuthService
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.*
import java.util.concurrent.atomic.AtomicReference

class ServiceTokenProvider(
    private val authService: ItmoAuthService
) {

    private val logger = LoggerFactory.getLogger(ServiceTokenProvider::class.java)

    data class CachedToken(
        val token: String,
        val expiresAt: Instant
    )

    private val cachedToken = AtomicReference<CachedToken?>()

    suspend fun getValidToken(): String? = withContext(Dispatchers.IO) {
        val cached = cachedToken.get()
        cached?.takeIf {
            Instant.now().isBefore(it.expiresAt.minusSeconds(300))
        }?.token?.let { return@withContext it } ?: run {
            val formattedString = cached?.expiresAt?.let { expiresAt ->
                ZonedDateTime.ofInstant(expiresAt, ZoneId.of("Europe/Moscow"))
                    .format(DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm:ss").withLocale(Locale("ru")))
            } ?: "N/A"
            logger.info("Cached token expired or not found, fetching new one. Expires at: $formattedString")
            findAndCacheValidToken()
        }
    }

    private suspend fun findAndCacheValidToken(): String? {
        val candidates = newSuspendedTransaction {
            UserStateEntity
                .selectAll()
                .orderBy(UserStateEntity.lastActivity to SortOrder.DESC)
                .limit(30)
                .associate { it.userId() to it.toUserState() }
        }

        for ((userId, userState) in candidates) {
            try {
                val sessionResult = authService.validateSession(true, userState, userId)
                val session = sessionResult.getOrNull() ?: continue

                val cached = CachedToken(
                    token = session.accessToken,
                    expiresAt = Instant.ofEpochMilli(session.expiresAt)
                )
                cachedToken.set(cached)
                return session.accessToken
            } catch (e: Exception) {
                continue
            }
        }
        return null
    }
}