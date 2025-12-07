package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BaseUserSessionTest {

    private data class AuthenticatedSession(val userId: Long) : BaseUserSession() {
        override val isAuthenticated: Boolean = true
        override val displayInfo: String = "User #$userId authenticated"
    }

    private data class UnauthenticatedSession(val guestId: Long) : BaseUserSession() {
        override val isAuthenticated: Boolean = false
        override val displayInfo: String = "Guest #$guestId"
    }

    @Test
    fun `should return true when session is authenticated`() {
        val session = AuthenticatedSession(42)

        assertTrue(session.isAuthenticated)
    }

    @Test
    fun `should return false when session is not authenticated`() {
        val session = UnauthenticatedSession(99)

        assertFalse(session.isAuthenticated)
    }

    @Test
    fun `should provide correct display info for authenticated user`() {
        val session = AuthenticatedSession(100)

        assertEquals("User #100 authenticated", session.displayInfo)
    }

    @Test
    fun `should provide correct display info for unauthenticated user`() {
        val session = UnauthenticatedSession(200)

        assertEquals("Guest #200", session.displayInfo)
    }

    @Test
    fun `should allow multiple implementations with different auth states`() {
        val authenticated = AuthenticatedSession(1)
        val unauthenticated = UnauthenticatedSession(2)

        assertTrue(authenticated.isAuthenticated)
        assertFalse(unauthenticated.isAuthenticated)
    }
}
