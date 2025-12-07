package ru.bright.security

import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

class RateLimiter {
    private val logger = LoggerFactory.getLogger(RateLimiter::class.java)
    private val attempts = ConcurrentHashMap<Long, CopyOnWriteArrayList<Long>>()
    
    fun checkLimit(
        userId: Long, 
        maxAttempts: Int = 5, 
        windowMs: Long = 60000
    ): Boolean {
        val now = System.currentTimeMillis()
        val userAttempts = attempts.computeIfAbsent(userId) { CopyOnWriteArrayList() }
        
        userAttempts.removeIf { it < now - windowMs }
        
        if (userAttempts.size >= maxAttempts) {
            logger.warn("Rate limit exceeded for user $userId: ${userAttempts.size} attempts in ${windowMs}ms")
            return false
        }
        
        userAttempts.add(now)
        return true
    }
    
    fun reset(userId: Long) {
        attempts.remove(userId)
    }
    
    fun cleanup() {
        val now = System.currentTimeMillis()
        val oldWindow = now - 3600000
        
        val keysToRemove = attempts.keys.filter { userId ->
            val timestamps = attempts[userId]
            timestamps?.all { it < oldWindow } == true
        }
        
        keysToRemove.forEach { attempts.remove(it) }
    }
}
