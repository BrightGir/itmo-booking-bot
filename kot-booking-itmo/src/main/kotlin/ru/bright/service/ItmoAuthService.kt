package ru.bright.service

import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.request.forms.*
import io.ktor.client.statement.*
import io.ktor.http.*
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.sql.update
import org.slf4j.LoggerFactory
import ru.bright.db.UserStateEntity
import ru.bright.json
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.service.auth.AuthService
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.*

@Serializable
data class TokenResponse(
    @SerialName("access_token") val accessToken: String,
    @SerialName("refresh_token") val refreshToken: String,
    @SerialName("expires_in") val expiresIn: Int
)

class ItmoAuthService(val clientFactory: ClientFactory) : AuthService<UserSession> {

    private val logger = LoggerFactory.getLogger(ItmoAuthService::class.java)
    private val providerUrl = "https://id.itmo.ru/auth/realms/itmo"
    private val tokenUrl = "$providerUrl/protocol/openid-connect/token"
    private val clientId = "student-personal-cabinet"
    private val redirectUri = "https://my.itmo.ru/login/callback"

    override suspend fun authenticate(userState: UserState<UserSession>, userChatId: Long, dataString: String): Result<UserSession> {
        val credentials = dataString.trim().split(" ", limit = 2)
        if (credentials.size != 2) {
            logger.warn("Invalid credentials format for user $userChatId")
            return Result.failure(IllegalArgumentException("Неверный формат. Используйте: логин пароль"))
        }
        val (username, password) = credentials

        logger.info("Authentication attempt for user $userChatId")
        val loginResult = performLogin(userState, username, password)
        return loginResult.map { tokenResponse ->
            val expiresInMillis = tokenResponse.expiresIn * 1000L
            val expiresAt = System.currentTimeMillis() + expiresInMillis
            UserSession(
                userChatId = userChatId,
                accessToken = tokenResponse.accessToken,
                refreshToken = tokenResponse.refreshToken,
                expiresAt = expiresAt,
                isAuthenticated = true
            )
        }
    }

    override suspend fun validateSession(withSave: Boolean, userState: UserState<UserSession>, userChatId: Long): Result<UserSession> {
        return runCatching {
            val currentSession = userState.userSession
                ?: throw SecurityException("Сессия не найдена, требуется вход.")

            val isTokenFresh = (currentSession.expiresAt - 60_000) > System.currentTimeMillis()
            if (isTokenFresh) {
                return@runCatching currentSession
            }
            val newTokens = refreshToken(currentSession.refreshToken).getOrThrow()

            val newExpiresInMillis = newTokens.expiresIn * 1000L
            val newExpiresAt = System.currentTimeMillis() + newExpiresInMillis
            val newSession = UserSession(
                userChatId = userChatId,
                accessToken = newTokens.accessToken,
                refreshToken = newTokens.refreshToken,
                expiresAt = newExpiresAt,
                isAuthenticated = true
            )

            val newState = userState.copy(userSession = newSession)

            if(withSave) {
                newSuspendedTransaction {
                    UserStateEntity.update({ UserStateEntity.userId eq userChatId }) {
                        it[stateJson] = json.encodeToString(
                            serializer = UserState.serializer(UserSession.serializer()),
                            value = newState
                        )
                    }
                }
            }
            newSession
        }
    }

    override suspend fun logout(userState: UserState<UserSession>, userChatId: Long): Result<UserSession> {
        return runCatching {
            val currentUserState = userState

            val loggedOutSession = UserSession(
                userChatId = userChatId,
                accessToken = "",
                refreshToken = "",
                expiresAt = 0L,
                isAuthenticated = false
            )

            val newState = currentUserState.copy(userSession = loggedOutSession)

            logger.info("User $userChatId logged out")
            loggedOutSession
        }
    }


    private suspend fun performLogin(userState: UserState<UserSession>, username: String, password: String): Result<TokenResponse> {

        return clientFactory.createDisposable().use { client ->
            runCatching {
                val codeVerifier = generateCodeVerifier()
                val codeChallenge = generateCodeChallenge(codeVerifier)

                val authPageResponse = client.get("$providerUrl/protocol/openid-connect/auth") {
                    parameter("response_type", "code")
                    parameter("client_id", clientId)
                    parameter("redirect_uri", redirectUri)
                    parameter("scope", "openid")
                    parameter("code_challenge_method", "S256")
                    parameter("code_challenge", codeChallenge)
                }
                val responseText = authPageResponse.bodyAsText()

                val actionRegex = """"loginAction":\s*"([^"]+)"""".toRegex()
                val match = actionRegex.find(responseText)

                val postUrl = match?.groupValues?.get(1)?.replace("&amp;", "&")
                    ?: throw IllegalStateException("Не удалось найти 'loginAction' в JavaScript-контексте страницы.")

                val authResponse = client.submitForm(
                    url = postUrl.replace("&amp;", "&"),
                    formParameters = Parameters.build {
                        append("username", username)
                        append("password", password)
                    }
                )

                if (authResponse.status != HttpStatusCode.Found) {
                    throw SecurityException("Неверный логин или пароль. Статус: ${authResponse.status}")
                }
                val locationUrl = authResponse.headers[HttpHeaders.Location]!!
                val code = Url(locationUrl).parameters["code"]!!

                val tokenHttpResponse = client.submitForm(
                    url = tokenUrl,
                    formParameters = Parameters.build {
                        append("grant_type", "authorization_code")
                        append("client_id", clientId)
                        append("redirect_uri", redirectUri)
                        append("code", code)
                        append("code_verifier", codeVerifier)
                    }
                )
                if (tokenHttpResponse.status != HttpStatusCode.OK) {
                    throw Exception("Не удалось обменять code на токен. Статус: ${tokenHttpResponse.status}")
                }
                tokenHttpResponse.body<TokenResponse>()
            }
        }

    }


    private suspend fun refreshToken(oldRefreshToken: String): Result<TokenResponse> {
        return clientFactory.createDisposable().use { client ->
            runCatching {
                val response = client.submitForm(
                    url = tokenUrl,
                    formParameters = Parameters.build {
                        append("grant_type", "refresh_token")
                        append("client_id", clientId)
                        append("refresh_token", oldRefreshToken)
                    }
                )
                if (response.status != HttpStatusCode.OK) {
                    throw Exception("Не удалось обновить токен. Войдите снова. Статус: ${response.status}")
                }
                response.body<TokenResponse>()
            }
        }
    }

    private fun generateCodeVerifier(): String {
        val random = SecureRandom()
        val bytes = ByteArray(32)
        random.nextBytes(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
    }

    private fun generateCodeChallenge(codeVerifier: String): String {
        val bytes = codeVerifier.toByteArray(Charsets.US_ASCII)
        val messageDigest = MessageDigest.getInstance("SHA-256")
        val digest = messageDigest.digest(bytes)
        return Base64.getUrlEncoder().withoutPadding().encodeToString(digest)
    }
}