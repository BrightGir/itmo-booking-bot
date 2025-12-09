package ru.bright.service

import io.mockk.coEvery
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.CustomUserStateRepository
import ru.bright.model.UserSession
import ru.bright.model.UserState

class ItmoAuthServiceTest {

    private val clientFactory: ClientFactory = mockk()
    private val userStateRepository: CustomUserStateRepository = mockk()
    private lateinit var authService: ItmoAuthService

    @BeforeEach
    fun setup() {
        authService = ItmoAuthService(clientFactory, userStateRepository)
    }

    @Nested
    inner class Authenticate {

        @Test
        fun `should fail with invalid credentials format - single word`() = runTest {
            val userState = UserState<UserSession>()

            val result = authService.authenticate(userState, 123L, "singleword")

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("Неверный формат") == true)
        }

        @Test
        fun `should fail with invalid credentials format - empty string`() = runTest {
            val userState = UserState<UserSession>()

            val result = authService.authenticate(userState, 456L, "")

            assertTrue(result.isFailure)
        }

    }

    @Nested
    inner class ValidateSession {

        @Test
        fun `should fail when session is null`() = runTest {
            val userState = UserState<UserSession>(userSession = null)

            val result = authService.validateSession(false, userState, 100L)

            assertTrue(result.isFailure)
            assertTrue(result.exceptionOrNull()?.message?.contains("Сессия не найдена") == true)
        }

        @Test
        fun `should return existing session when token is fresh`() = runTest {
            val futureExpiry = System.currentTimeMillis() + 3600000
            val session = UserSession(
                userChatId = 200L,
                accessToken = "fresh_token",
                refreshToken = "refresh_token",
                expiresAt = futureExpiry,
                isAuthenticated = true
            )
            val userState = UserState(userSession = session)

            val result = authService.validateSession(false, userState, 200L)

            assertTrue(result.isSuccess)
            assertEquals("fresh_token", result.getOrNull()?.accessToken)
        }

        @Test
        fun `should detect expired token`() = runTest {
            val pastExpiry = System.currentTimeMillis() - 1000
            val session = UserSession(
                userChatId = 300L,
                accessToken = "expired_token",
                refreshToken = "refresh_token",
                expiresAt = pastExpiry,
                isAuthenticated = true
            )
            val userState = UserState(userSession = session)

            val result = authService.validateSession(false, userState, 300L)

            assertTrue(result.isFailure)
        }

        @Test
        fun `should detect token expiring soon`() = runTest {
            val soonExpiry = System.currentTimeMillis() + 30000
            val session = UserSession(
                userChatId = 400L,
                accessToken = "expiring_token",
                refreshToken = "refresh_token",
                expiresAt = soonExpiry,
                isAuthenticated = true
            )
            val userState = UserState(userSession = session)

            val result = authService.validateSession(false, userState, 400L)

            assertTrue(result.isFailure)
        }
    }

    @Nested
    inner class Logout {

        @Test
        fun `should create logged out session`() = runTest {
            val authenticatedSession = UserSession(
                userChatId = 500L,
                accessToken = "token",
                refreshToken = "refresh",
                expiresAt = System.currentTimeMillis() + 3600000,
                isAuthenticated = true
            )
            val userState = UserState(userSession = authenticatedSession)

            val result = authService.logout(userState, 500L)

            assertTrue(result.isSuccess)
            val loggedOutSession = result.getOrNull()
            assertFalse(loggedOutSession?.isAuthenticated == true)
            assertEquals("", loggedOutSession?.accessToken)
            assertEquals("", loggedOutSession?.refreshToken)
            assertEquals(0L, loggedOutSession?.expiresAt)
        }

        @Test
        fun `should preserve user chat ID after logout`() = runTest {
            val session = UserSession(
                userChatId = 600L,
                accessToken = "token",
                refreshToken = "refresh",
                expiresAt = System.currentTimeMillis(),
                isAuthenticated = true
            )
            val userState = UserState(userSession = session)

            val result = authService.logout(userState, 600L)

            assertEquals(600L, result.getOrNull()?.userChatId)
        }

        @Test
        fun `should succeed even without existing session`() = runTest {
            val userState = UserState<UserSession>()

            val result = authService.logout(userState, 700L)

            assertTrue(result.isSuccess)
        }
    }
}
