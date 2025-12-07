package ru.bright.service.provider

import ru.bright.model.TimeSlot
import java.util.concurrent.ConcurrentHashMap

class CacheProvider {
    private val cache = ConcurrentHashMap<Long, TimeSlot>()

    fun getAll(): List<TimeSlot> = cache.values.toList()

    fun getById(lessonId: Long): TimeSlot? = cache[lessonId]

    fun update(newSlots: List<TimeSlot>) {
        cache.clear()
        newSlots.forEach { cache[it.id] = it }
    }

}