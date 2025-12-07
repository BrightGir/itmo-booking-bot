package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class SignStatusTest {

    @Test
    fun `should create allowed sign status without reasons`() {
        val status = SignStatus(
            isAllowed = true,
            reasons = null
        )

        assertTrue(status.isAllowed)
        assertNull(status.reasons)
    }

    @Test
    fun `should create disallowed sign status with reasons`() {
        val reasons = listOf(
            "Нет свободных мест",
            "Вы уже записаны на это занятие"
        )

        val status = SignStatus(
            isAllowed = false,
            reasons = reasons
        )

        assertFalse(status.isAllowed)
        assertEquals(2, status.reasons?.size)
        assertTrue(status.reasons?.contains("Нет свободных мест") == true)
    }

    @Test
    fun `should handle single reason`() {
        val status = SignStatus(
            isAllowed = false,
            reasons = listOf("Занятие началось")
        )

        assertFalse(status.isAllowed)
        assertEquals(1, status.reasons?.size)
        assertEquals("Занятие началось", status.reasons?.first())
    }

    @Test
    fun `should handle empty reasons list`() {
        val status = SignStatus(
            isAllowed = false,
            reasons = emptyList()
        )

        assertFalse(status.isAllowed)
        assertTrue(status.reasons?.isEmpty() == true)
    }
}
