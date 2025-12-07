package ru.bright.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDateTime
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.*

@Serializable
data class TimeSlot(
    val id: Long,
    @SerialName("time_slot_start")
    val timeStart: String,

    @SerialName("time_slot_end")
    val timeEnd: String,

    @SerialName("section_name")
    val sectionName: String,

    @SerialName("room_name")
    val roomName: String?,

    @SerialName("teacher_fio")
    val teacherName: String?,

    @SerialName("type_id")
    val lessonTypeId: Int?,

    @SerialName("available")
    val availableSlots: Int?,

    @SerialName("limit")
    val maxSlots: Int?,

    val date: String
) {
    override fun toString(): String {
        val cleanRoom = roomName ?: "Место не указано"
        val cleanTeacher = teacherName ?: "Преподаватель не указан"

        val prettyDate = try {
            val parsed = ZonedDateTime.parse(date)
            val formatter = DateTimeFormatter.ofPattern("dd.MM.yyyy (EEEE)", Locale("ru"))
            parsed.format(formatter)
        } catch (e: Exception) {
            date
        }
        val prettyLessonType = LessonType.entries.firstOrNull { it.id == lessonTypeId }?.description ?: "Неизвестный вид занятия"
        val slotsString = "Мест: ${availableSlots ?: 0}/${maxSlots ?: 0}"

        return """
        ╭─ $prettyLessonType
        │ 
        │  $sectionName
        │  $prettyDate
        │  $timeStart — $timeEnd
        │  
        │  ${roomName ?: "Аудитория не указана"}
        │  ${teacherName ?: "Преподаватель не указан"}
        │  
        ╰─ Мест: ${availableSlots ?: 0} из ${maxSlots ?: 0}  ·  **ID для записи:** `$id`
    """.trimIndent()
    }
}

@Serializable
data class DaySchedule(
    val date: String,
    val lessons: List<TimeSlot>? = null
)

@Serializable
data class SignStatus(
    @SerialName("can_sign_in")
    val isAllowed: Boolean,

    @SerialName("unavailable_reasons")
    val reasons: List<String>? = null
)


@Serializable
data class ScheduleResponse(
    @SerialName("error_code")
    val errorCode: Int,

    @SerialName("error_message")
    val errorMessage: String? = null,

    val result: List<DaySchedule>? = null
)
