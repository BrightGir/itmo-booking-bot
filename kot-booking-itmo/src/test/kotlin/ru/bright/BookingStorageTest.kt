package ru.bright

import BookingEntity
import io.mockk.mockk
import ru.bright.service.scheduler.GlobalScheduler
import kotlinx.coroutines.*
import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.transactions.TransactionManager
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir
import ru.bright.db.UserStateEntity
import ru.bright.db.connectSqlite
import ru.bright.db.sqlitePool
import ru.bright.model.UserState
import java.nio.file.Path
import kotlin.test.*

class BookingStorageTest {
    @TempDir lateinit var dir: Path
    private val url get() = "jdbc:sqlite:" + dir.resolve("test.db")
    private val repository = CustomUserStateRepository()

    private fun withDatabase(block: suspend com.zaxxer.hikari.HikariDataSource.() -> Unit) {
        val pool = sqlitePool(url)
        val db = connectSqlite(pool)
        try {
            runBlocking { pool.block() }
        } finally {
            TransactionManager.closeAndUnregister(db)
            pool.close()
        }
    }

    @Test fun missingTableIsNotMissingUser() = withDatabase {
        assertFailsWith<java.sql.SQLException> { repository.find(1L) }
    }

    @Test fun failedSaveIsVisible() = withDatabase {
        assertFailsWith<java.sql.SQLException> { repository.save(1L, UserState()) }
    }

    @Test fun fiveConnectionsCanBeUsedAtOnce() {
        sqlitePool(url).use { pool ->
            val held = mutableListOf<java.sql.Connection>()
            try {
                repeat(5) { held.add(pool.connection) }
                assertEquals(5, pool.hikariPoolMXBean.activeConnections)
                held.forEach { assertTrue(it.isValid(1)) }
            } finally {
                held.forEach { it.close() }
            }
        }
    }

    @Test fun queueCanRunAgainAfterPoolTimeout() = withDatabase {
        transaction { SchemaUtils.create(UserStateEntity, BookingEntity) }
        val scheduler = GlobalScheduler(mockk(), mockk(), mockk(), mockk(), mockk())
        val held = mutableListOf<java.sql.Connection>()
        try {
            try {
                repeat(maximumPoolSize) { held.add(connection) }
                assertFailsWith<java.sql.SQLException> {
                    scheduler.processAutoBookingQueue { _, _ -> fail("Empty queue") }
                }
            } finally {
                held.forEach { it.close() }
            }
            currentCoroutineContext().ensureActive()
            scheduler.processAutoBookingQueue { _, _ -> fail("Empty queue") }
        } finally {
            scheduler.stop()
        }
    }

    @Test fun sqliteSettings() {
        sqlitePool(url).use { pool ->
            assertEquals(5, pool.maximumPoolSize)
            pool.connection.use { connection ->
                connection.createStatement().use { statement ->
                    fun pragma(name: String) = statement.executeQuery("PRAGMA $name").use {
                        assertTrue(it.next())
                        it.getString(1)
                    }
                    assertEquals("wal", pragma("journal_mode"))
                    assertEquals("2000", pragma("busy_timeout"))
                }
            }
        }
    }

    @Test fun externalWriterCannotSilentlyLoseASave() = withDatabase {
        transaction { SchemaUtils.create(UserStateEntity) }
        repository.save(1L, UserState())
        java.sql.DriverManager.getConnection(url).use { other ->
            other.createStatement().use { sql ->
                sql.execute("BEGIN IMMEDIATE")
                try {
                    assertNotNull(repository.find(1L))
                    val failure = assertFailsWith<java.sql.SQLException> {
                        repository.save(2L, UserState())
                    }
                    assertTrue(failure.message.orEmpty().contains("SQLITE_BUSY"))
                } finally {
                    sql.execute("ROLLBACK")
                }
            }
        }
        assertNull(repository.find(2L))
        repository.save(2L, UserState())
        assertNotNull(repository.find(2L))
    }

    @Test fun concurrentSavesPersist() = withDatabase {
        transaction { SchemaUtils.create(UserStateEntity) }
        assertNull(repository.find(1L))
        coroutineScope {
            for (id in 1L..40L) launch { repository.save(id, UserState()) }
        }
        for (id in 1L..40L) assertNotNull(repository.find(id))
    }

    @Test fun queueCompletesAllEntriesWithBoundedConcurrency() = withDatabase {
        transaction {
            SchemaUtils.create(UserStateEntity, BookingEntity)
            for (user in 0L..6L) {
                UserStateEntity.insert {
                    it[userId] = user
                    it[stateJson] = "{}"
                }
            }
            for (slot in 1L..35L) {
                BookingEntity.insert {
                    it[userId] = slot % 7
                    it[timeSlotId] = slot
                }
            }
        }
        val scheduler = GlobalScheduler(mockk(), mockk(), mockk(), mockk(), mockk())
        val active = mutableSetOf<Long>()
        val visited = mutableListOf<Long>()
        var peak = 0
        try {
            scheduler.processAutoBookingQueue { user, slot ->
                assertTrue(active.add(user))
                peak = maxOf(peak, active.size)
                delay(5)
                visited.add(slot)
                active.remove(user)
                if (slot == 1L) error("single booking failed")
            }
            assertEquals((1L..35L).toList(), visited.sorted())
            assertTrue(peak in 2..4)
            assertTrue(active.isEmpty())
        } finally {
            scheduler.stop()
        }
    }
}
