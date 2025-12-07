package ru.bright.service.security

import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

class GlobalRateLimiter(
    private val maxCommandsPerMinute: Int = 20,
    private val maxCallbacksPerMinute: Int = 30
) {
    
    private val logger = LoggerFactory.getLogger(GlobalRateLimiter::class.java)
    
    private data class WindowCounter (
        val count: AtomicInteger = AtomicInteger(0),
        val windowStart: AtomicLong = AtomicLong(System.currentTimeMillis())
    )
    
    private val commandWindows = ConcurrentHashMap<Long, WindowCounter>()
    private val callbackWindows = ConcurrentHashMap<Long, WindowCounter>()
    
    fun checkCommand(userId: Long): Boolean {
        return checkLimit(userId, commandWindows, maxCommandsPerMinute, "command")
    }
    
    fun checkCallback(userId: Long): Boolean {
        return checkLimit(userId, callbackWindows, maxCallbacksPerMinute, "callback")
    }

    private fun checkLimit(
        userId: Long,
        windowsMap: ConcurrentHashMap<Long, WindowCounter>,
        maxAttempts: Int,
        operationType: String
    ): Boolean {
        val window = windowsMap.computeIfAbsent(userId) { WindowCounter() }
        val now = System.currentTimeMillis()

        while (true) {
            val windowStart = window.windowStart.get()
            val windowAge = now - windowStart

            if (windowAge >= 60_000) {
                if (window.windowStart.compareAndSet(windowStart, now)) {
                    window.count.set(1)
                    return true
                }
                continue
            }

            val currentCount = window.count.incrementAndGet()

            if (currentCount > maxAttempts) {
                if (currentCount == maxAttempts + 1) {
                    logger.warn("Rate limit exceeded for user $userId: $operationType ($currentCount/$maxAttempts per minute)")
                }
                return false
            }

            return true
        }
    }
    
    fun cleanup() {
        val now = System.currentTimeMillis()
        val oldWindow = now - 3600000
        
        cleanupMap(commandWindows, oldWindow)
        cleanupMap(callbackWindows, oldWindow)
    }
    
    private fun cleanupMap(map: ConcurrentHashMap<Long, WindowCounter>, oldWindow: Long) {
        val keysToRemove = map.entries.filter { (_, window) ->
            window.windowStart.get() < oldWindow
        }.map { it.key }
        
        keysToRemove.forEach { map.remove(it) }
        
        if (keysToRemove.isNotEmpty()) {
            logger.debug("Cleaned up ${keysToRemove.size} old rate limit entries")
        }
    }
}