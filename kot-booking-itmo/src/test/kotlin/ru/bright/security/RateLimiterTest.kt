package ru.bright.security

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class RateLimiterTest {

    private lateinit var rateLimiter: RateLimiter

    @BeforeEach
    fun setup() {
        rateLimiter = RateLimiter()
    }

    @Test
    fun `should allow requests within limit`() {
        val userId = 123L

        repeat(5) {
            assertTrue(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000))
        }
    }

    @Test
    fun `should block requests exceeding limit`() {
        val userId = 456L

        repeat(5) {
            rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000)
        }

        assertFalse(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000))
    }

    @Test
    fun `should reset after time window expires`() {
        val userId = 789L

        repeat(5) {
            rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 100)
        }

        assertFalse(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 100))

        Thread.sleep(150)

        assertTrue(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 100))
    }

    @Test
    fun `should handle different users independently`() {
        val user1 = 111L
        val user2 = 222L

        repeat(5) {
            rateLimiter.checkLimit(user1, maxAttempts = 5, windowMs = 60000)
        }

        assertFalse(rateLimiter.checkLimit(user1, maxAttempts = 5, windowMs = 60000))
        assertTrue(rateLimiter.checkLimit(user2, maxAttempts = 5, windowMs = 60000))
    }

    @Test
    fun `should reset user attempts manually`() {
        val userId = 333L

        repeat(5) {
            rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000)
        }

        assertFalse(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000))

        rateLimiter.reset(userId)

        assertTrue(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000))
    }

    @Test
    fun `should cleanup old attempts`() {
        val userId = 444L

        repeat(3) {
            rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 100)
        }

        Thread.sleep(150)

        rateLimiter.cleanup()

        assertTrue(rateLimiter.checkLimit(userId, maxAttempts = 5, windowMs = 60000))
    }
}
