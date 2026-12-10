package ru.bright.service.provider

import ru.bright.model.TimeSlot

class CacheProvider {
    @Volatile
    private var cache: Map<Long, TimeSlot> = emptyMap()

    fun getAll(): List<TimeSlot> = cache.values.toList()

    fun getById(lessonId: Long): TimeSlot? = cache[lessonId]

    fun update(newSlots: List<TimeSlot>) {
        cache = newSlots.associateBy { it.id }
    }
}
