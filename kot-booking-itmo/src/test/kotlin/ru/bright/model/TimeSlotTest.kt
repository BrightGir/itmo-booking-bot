package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TimeSlotTest {

    @Test
    fun `should create time slot with all required fields`() {
        val timeSlot = TimeSlot(
            id = 12345L,
            timeStart = "10:00",
            timeEnd = "11:30",
            sectionName = "Волейбол",
            roomName = "Спортзал 1",
            teacherName = "Иванов И.И.",
            lessonTypeId = 6,
            availableSlots = 5,
            maxSlots = 20,
            date = "2024-01-15T10:00:00+03:00"
        )

        assertEquals(12345L, timeSlot.id)
        assertEquals("Волейбол", timeSlot.sectionName)
        assertEquals(5, timeSlot.availableSlots)
    }

    @Test
    fun `should handle null room and teacher names`() {
        val timeSlot = TimeSlot(
            id = 1L,
            timeStart = "14:00",
            timeEnd = "15:30",
            sectionName = "Баскетбол",
            roomName = null,
            teacherName = null,
            lessonTypeId = 2,
            availableSlots = 10,
            maxSlots = 15,
            date = "2024-01-16T14:00:00+03:00"
        )

        val output = timeSlot.toString()
        assertTrue(output.contains("Аудитория не указана"))
        assertTrue(output.contains("Преподаватель не указан"))
    }

    @Test
    fun `should display correct slot availability`() {
        val timeSlot = TimeSlot(
            id = 2L,
            timeStart = "16:00",
            timeEnd = "17:30",
            sectionName = "Футбол",
            roomName = "Поле",
            teacherName = "Петров П.П.",
            lessonTypeId = 6,
            availableSlots = 3,
            maxSlots = 12,
            date = "2024-01-17T16:00:00+03:00"
        )

        val output = timeSlot.toString()
        assertTrue(output.contains("3 из 12"))
    }

    @Test
    fun `should handle zero available slots`() {
        val timeSlot = TimeSlot(
            id = 3L,
            timeStart = "18:00",
            timeEnd = "19:30",
            sectionName = "Плавание",
            roomName = "Бассейн",
            teacherName = "Сидоров С.С.",
            lessonTypeId = 2,
            availableSlots = 0,
            maxSlots = 8,
            date = "2024-01-18T18:00:00+03:00"
        )

        val output = timeSlot.toString()
        assertTrue(output.contains("0 из 8"))
    }

    @Test
    fun `should include lesson type in output`() {
        val regularLesson = TimeSlot(
            id = 4L,
            timeStart = "09:00",
            timeEnd = "10:30",
            sectionName = "Йога",
            roomName = "Зал 2",
            teacherName = "Медведев М.М.",
            lessonTypeId = 6,
            availableSlots = 7,
            maxSlots = 10,
            date = "2024-01-19T09:00:00+03:00"
        )

        val sectionLesson = regularLesson.copy(lessonTypeId = 2)

        assertTrue(regularLesson.toString().contains("Обычное занятие"))
        assertTrue(sectionLesson.toString().contains("Секция"))
    }

    @Test
    fun `should include slot ID in output for booking`() {
        val timeSlot = TimeSlot(
            id = 99999L,
            timeStart = "11:00",
            timeEnd = "12:30",
            sectionName = "Бадминтон",
            roomName = "Корт 3",
            teacherName = "Козлов К.К.",
            lessonTypeId = 6,
            availableSlots = 4,
            maxSlots = 6,
            date = "2024-01-20T11:00:00+03:00"
        )

        val output = timeSlot.toString()
        assertTrue(output.contains("99999"))
        assertTrue(output.contains("ID для записи"))
    }
}
