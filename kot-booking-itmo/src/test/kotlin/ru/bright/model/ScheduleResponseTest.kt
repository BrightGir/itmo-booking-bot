package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class ScheduleResponseTest {

    @Test
    fun `should create successful response with schedule data`() {
        val lessons = listOf(
            TimeSlot(
                id = 1L,
                timeStart = "10:00",
                timeEnd = "11:30",
                sectionName = "Волейбол",
                roomName = "Зал 1",
                teacherName = "Иванов И.И.",
                lessonTypeId = 6,
                availableSlots = 5,
                maxSlots = 20,
                date = "2024-01-15T10:00:00+03:00"
            )
        )

        val daySchedule = DaySchedule(
            date = "2024-01-15",
            lessons = lessons
        )

        val response = ScheduleResponse(
            errorCode = 0,
            errorMessage = null,
            result = listOf(daySchedule)
        )

        assertEquals(0, response.errorCode)
        assertNull(response.errorMessage)
        assertEquals(1, response.result?.size)
        assertEquals(1, response.result?.first()?.lessons?.size)
    }

    @Test
    fun `should create error response without schedule data`() {
        val response = ScheduleResponse(
            errorCode = 401,
            errorMessage = "Unauthorized",
            result = null
        )

        assertEquals(401, response.errorCode)
        assertEquals("Unauthorized", response.errorMessage)
        assertNull(response.result)
    }

    @Test
    fun `should handle empty day schedule`() {
        val daySchedule = DaySchedule(
            date = "2024-01-16",
            lessons = null
        )

        assertEquals("2024-01-16", daySchedule.date)
        assertNull(daySchedule.lessons)
    }

    @Test
    fun `should create day schedule with multiple lessons`() {
        val lessons = listOf(
            TimeSlot(1L, "10:00", "11:30", "Волейбол", "Зал 1", "Иванов", 6, 5, 20, "2024-01-15T10:00:00+03:00"),
            TimeSlot(2L, "12:00", "13:30", "Баскетбол", "Зал 2", "Петров", 2, 3, 15, "2024-01-15T12:00:00+03:00"),
            TimeSlot(3L, "14:00", "15:30", "Футбол", "Поле", "Сидоров", 6, 8, 25, "2024-01-15T14:00:00+03:00")
        )

        val daySchedule = DaySchedule(
            date = "2024-01-15",
            lessons = lessons
        )

        assertEquals(3, daySchedule.lessons?.size)
    }
}
