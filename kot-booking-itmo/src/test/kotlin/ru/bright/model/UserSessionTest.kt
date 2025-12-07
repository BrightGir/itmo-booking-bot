package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class UserSessionTest {

    @Test
    fun `should create authenticated session with valid tokens`() {
        val session = UserSession(
            userChatId = 123L,
            accessToken = "access_token_abc",
            refreshToken = "refresh_token_xyz",
            expiresAt = System.currentTimeMillis() + 3600000,
            isAuthenticated = true
        )

        assertTrue(session.isAuthenticated)
        assertEquals("access_token_abc", session.accessToken)
        assertEquals("refresh_token_xyz", session.refreshToken)
    }

    @Test
    fun `should create unauthenticated session with empty tokens`() {
        val session = UserSession(
            userChatId = 456L,
            accessToken = "",
            refreshToken = "",
            expiresAt = 0L,
            isAuthenticated = false
        )

        assertFalse(session.isAuthenticated)
        assertEquals("", session.accessToken)
        assertEquals("", session.refreshToken)
        assertEquals(0L, session.expiresAt)
    }

    @Test
    fun `should include authentication status in display info`() {
        val authenticatedSession = UserSession(
            userChatId = 789L,
            accessToken = "token",
            refreshToken = "refresh",
            expiresAt = System.currentTimeMillis(),
            isAuthenticated = true
        )

        val unauthenticatedSession = authenticatedSession.copy(isAuthenticated = false)

        assertTrue(authenticatedSession.displayInfo.contains("true"))
        assertTrue(unauthenticatedSession.displayInfo.contains("false"))
    }

    @Test
    fun `should handle token expiration time correctly`() {
        val currentTime = System.currentTimeMillis()
        val oneHourLater = currentTime + 3600000

        val session = UserSession(
            userChatId = 100L,
            accessToken = "token",
            refreshToken = "refresh",
            expiresAt = oneHourLater,
            isAuthenticated = true
        )

        assertTrue(session.expiresAt > currentTime)
    }

    @Test
    fun `should allow copying session with updated fields`() {
        val originalSession = UserSession(
            userChatId = 200L,
            accessToken = "old_token",
            refreshToken = "old_refresh",
            expiresAt = 1000L,
            isAuthenticated = true
        )

        val updatedSession = originalSession.copy(
            accessToken = "new_token",
            refreshToken = "new_refresh",
            expiresAt = 2000L
        )

        assertEquals("new_token", updatedSession.accessToken)
        assertEquals("new_refresh", updatedSession.refreshToken)
        assertEquals(2000L, updatedSession.expiresAt)
        assertEquals(200L, updatedSession.userChatId)
        assertTrue(updatedSession.isAuthenticated)
    }
}
