package ru.bright.db

import BookingEntity
import com.zaxxer.hikari.HikariConfig
import com.zaxxer.hikari.HikariDataSource
import org.jetbrains.exposed.sql.Database
import org.jetbrains.exposed.sql.SchemaUtils
import org.jetbrains.exposed.sql.transactions.transaction
import org.slf4j.LoggerFactory

object DatabaseManager {

    private val logger = LoggerFactory.getLogger(DatabaseManager::class.java)

    private val dataSource = HikariConfig().apply {
        jdbcUrl = System.getenv("DATASOURCE_URL") ?: run {
            logger.error("DATASOURCE_URL environment variable not set")
            throw IllegalStateException("DATASOURCE_URL is required")
        }
        driverClassName = "org.sqlite.JDBC"
        maximumPoolSize = 10
    }.let { HikariDataSource(it) }

    fun init() {
        Database.connect(dataSource)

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