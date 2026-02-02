package ru.bright.model

enum class LessonType(val id: Int, val description: String) {
    // type_id
    DEFAULT(6, "Обычное занятие"),
    EXTERNAT(7, "Экстернат"),
    SECTION(2, "Секция"),
    EXTERNAL(8, "Дополнительное занятие"),
    DOPSA(5, "Допса")
}