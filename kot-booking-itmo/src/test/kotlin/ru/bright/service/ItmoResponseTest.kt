package ru.bright.service

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class ItmoResponseTest {

    @Test
    fun `should create success response with error code zero`() {
        val response = ItmoResponse(
            errorCode = 0,
            errorMessage = null
        )

        assertEquals(0, response.errorCode)
        assertNull(response.errorMessage)
    }

    @Test
    fun `should create error response with message`() {
        val response = ItmoResponse(
            errorCode = 137,
            errorMessage = "Нет свободных мест"
        )

        assertEquals(137, response.errorCode)
        assertEquals("Нет свободных мест", response.errorMessage)
    }

    @Test
    fun `should handle unauthorized error`() {
        val response = ItmoResponse(
            errorCode = 401,
            errorMessage = "Unauthorized"
        )

        assertEquals(401, response.errorCode)
        assertEquals("Unauthorized", response.errorMessage)
    }

    @Test
    fun `should handle generic error`() {
        val response = ItmoResponse(
            errorCode = 500,
            errorMessage = "Internal Server Error"
        )

        assertEquals(500, response.errorCode)
        assertEquals("Internal Server Error", response.errorMessage)
    }
}
