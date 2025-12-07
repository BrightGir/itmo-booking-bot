package ru.bright.model

enum class LessonType(val id: Int, val description: String) {
    DEFAULT(6, "Обычное занятие"),
    EXTERNAT(7, "Экстернат"),
    SECTION(2, "Секция")
}