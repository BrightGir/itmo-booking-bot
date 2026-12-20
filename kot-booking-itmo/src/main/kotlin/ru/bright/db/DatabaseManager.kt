package ru.bright.db

import BookingEntity
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.sql.Transaction
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.DatabaseConfig
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory

object DatabaseManager {

    private val logger = LoggerFactory.getLogger(DatabaseManager::class.java)

    private val dataSource by lazy {
        sqlitePool(checkNotNull(System.getenv("DATASOURCE_URL")) { "DATASOURCE_URL is required" })
    }

    fun init() {
        connectSqlite(dataSource)

        try {
            transaction {
                SchemaUtils.create(UserStateEntity, BookingEntity)
            }
            logger.info("✅ Database initialized and tables checked.")
        } catch (e: Exception) {
            logger.error("❌ Error initializing database: ${e.message}", e)
            throw e
        }
    }

    fun close() {
        try {
            dataSource.close()
            logger.info("Database connection pool closed")
        } catch (e: Exception) {
            logger.error("Error closing database connection pool", e)
        }
    }
}

internal fun sqlitePool(url: String) = HikariDataSource(HikariConfig().apply {
    jdbcUrl = url
    driverClassName = "org.sqlite.JDBC"
    maximumPoolSize = 5
    connectionTimeout = 2_000
    addDataSourceProperty("busy_timeout", "2000")
    addDataSourceProperty("journal_mode", "WAL")
})

internal fun connectSqlite(pool: HikariDataSource) = Database.connect(
    pool, databaseConfig = DatabaseConfig {
        // Leave room for both pool acquisition and SQLite waiting inside the 5s deadline.
        defaultMaxAttempts = 1
    }
)

private val writer = Mutex()

// Keep blocking JDBC work on IO. A failed transaction must leave the caller able to retry.
internal suspend fun <T> sqliteTransaction(block: Transaction.() -> T): T =
    withContext(Dispatchers.IO) { transaction { block() } }

// Acquire the writer lock before borrowing a connection so readers can still use the pool.
internal suspend fun <T> sqliteWrite(block: Transaction.() -> T): T =
    writer.withLock { sqliteTransaction(block) }
