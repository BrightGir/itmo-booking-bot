package ru.bright.db

import BookingEntity
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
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
    // Serialize all transactions, including queue changes outside the state repository.
    maximumPoolSize = 1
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
