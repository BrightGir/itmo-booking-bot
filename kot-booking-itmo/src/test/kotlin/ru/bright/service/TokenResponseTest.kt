package ru.bright.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TokenResponseTest {

    @Test
    fun `should create token response with all fields`() {
        val tokenResponse = TokenResponse(
            accessToken = "access_token_123",
            refreshToken = "refresh_token_456",
            expiresIn = 3600
        )

        assertEquals("access_token_123", tokenResponse.accessToken)
        assertEquals("refresh_token_456", tokenResponse.refreshToken)
        assertEquals(3600, tokenResponse.expiresIn)
    }

    @Test
    fun `should handle different expiration times`() {
        val shortLived = TokenResponse("token1", "refresh1", 300)
        val longLived = TokenResponse("token2", "refresh2", 86400)

        assertEquals(300, shortLived.expiresIn)
        assertEquals(86400, longLived.expiresIn)
    }

    @Test
    fun `should allow copying with updated tokens`() {
        val original = TokenResponse("old_access", "old_refresh", 1800)
        val updated = original.copy(accessToken = "new_access", refreshToken = "new_refresh")

        assertEquals("new_access", updated.accessToken)
        assertEquals("new_refresh", updated.refreshToken)
        assertEquals(1800, updated.expiresIn)
    }
}
