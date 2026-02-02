package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class LessonTypeTest {

    @Test
    fun `should have correct IDs for all lesson types`() {
        assertEquals(6, LessonType.DEFAULT.id)
        assertEquals(7, LessonType.EXTERNAT.id)
        assertEquals(2, LessonType.SECTION.id)
        assertEquals(5, LessonType.DOPSA.id)
        assertEquals(8, LessonType.EXTERNAL.id)
    }

    @Test
    fun `should have correct descriptions`() {
        assertEquals("Обычное занятие", LessonType.DEFAULT.description)
        assertEquals("Экстернат", LessonType.EXTERNAT.description)
        assertEquals("Секция", LessonType.SECTION.description)
        assertEquals("Дополнительное занятие", LessonType.EXTERNAL.description)
        assertEquals("Допса", LessonType.DOPSA.description)
    }

    @Test
    fun `should find lesson type by ID`() {
        val defaultType = LessonType.entries.firstOrNull { it.id == 6 }
        val sectionType = LessonType.entries.firstOrNull { it.id == 2 }
        val externatType = LessonType.entries.firstOrNull { it.id == 7 }

        assertEquals(LessonType.DEFAULT, defaultType)
        assertEquals(LessonType.SECTION, sectionType)
        assertEquals(LessonType.EXTERNAT, externatType)
    }

    @Test
    fun `should contain all expected lesson types`() {
        val lessonTypes = LessonType.entries

        assertEquals(5, lessonTypes.size)
        assertTrue(lessonTypes.contains(LessonType.DEFAULT))
        assertTrue(lessonTypes.contains(LessonType.EXTERNAT))
        assertTrue(lessonTypes.contains(LessonType.SECTION))
        assertTrue(lessonTypes.contains(LessonType.EXTERNAL))
        assertTrue(lessonTypes.contains(LessonType.DOPSA))
    }

    @Test
    fun `should return null for unknown lesson type ID`() {
        val unknownType = LessonType.entries.firstOrNull { it.id == 999 }

        assertEquals(null, unknownType)
    }
}
