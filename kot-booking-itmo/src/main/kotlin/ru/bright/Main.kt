package ru.bright

import kotlinx.serialization.json.Json
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.transaction
import org.jetbrains.exposed.sql.upsert
import org.slf4j.LoggerFactory
import ru.bright.db.DatabaseManager
import ru.bright.db.UserStateEntity
import ru.bright.db.UserStateEntity.toUserState
import ru.bright.model.TimeSlot
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.security.TokenEncryption
import ru.bright.service.*
import ru.bright.service.callback.DataCallbackDataHandler
import ru.bright.service.defaults.DefaultMessageProvider
import ru.bright.service.provider.CacheProvider
import ru.bright.service.provider.ItmoTimeSlotsProvider
import ru.bright.service.provider.ItmoUserBookingsDataProvider
import ru.bright.service.provider.ServiceTokenProvider
import ru.bright.service.render.BookingsPaginationPresenter
import ru.bright.service.render.ResultsPaginationPresenter
import ru.bright.service.scheduler.GlobalScheduler
import ru.bright.service.security.GlobalRateLimiter

val json = Json { ignoreUnknownKeys = true; prettyPrint = true }
private val logger = LoggerFactory.getLogger("MainKt")

fun main() {
    logger.info("🚀 Starting Booking Itmo Bot...")

    DatabaseManager.init()

    val cacheProvider = CacheProvider()
    val userAgentProvider = UserAgentProvider()
    val clientFactory = ClientFactory(userAgentProvider)
    val messageProvider = DefaultMessageProvider("messages")
    val userStateRepository = CustomUserStateRepository()
    val authService = ItmoAuthService(clientFactory, userStateRepository)
    val bookService = ItmoBookService(clientFactory, authService, cacheProvider)
    val dataProvider = ItmoTimeSlotsProvider(cacheProvider)
    val bookingsDataProvider = ItmoUserBookingsDataProvider(cacheProvider)

    val botToken = System.getenv("BOT_TOKEN") ?: run {
        logger.error("⚠️  BOT_TOKEN environment variable not set")
        logger.error("Please set your Telegram bot token:")
        logger.error("  export BOT_TOKEN='your_token_here'")
        return
    }

    val resultsPaginationPresenter = ResultsPaginationPresenter(messageProvider, dataProvider, headerBuilder = {"Доступные занятия"})
    val bookingsPaginationPresenter = BookingsPaginationPresenter(messageProvider, bookingsDataProvider, headerBuilder = {"Ваши бронирования"})

    val resultsCallBackHandler = DataCallbackDataHandler(resultsPaginationPresenter)
    val bookingsCallBackHandler = DataCallbackDataHandler(bookingsPaginationPresenter)

    val stepFactory = ItmoStepFactory(
        messageProvider,
        authService,
        bookService,
        resultsPaginationPresenter,
        bookingsPaginationPresenter,
    )

    val serviceTokenProvider = ServiceTokenProvider(authService)
    val scheduler = GlobalScheduler(cacheProvider, clientFactory, serviceTokenProvider, bookService, authService)

    val bot = BookingBot(
        stepFactory,
        userStateRepository,
        listOf(resultsCallBackHandler, bookingsCallBackHandler),
        botToken,
        messageProvider
    )

    stepFactory.itmoBot = bot.telegramBot
    scheduler.bot = bot.telegramBot

    Runtime.getRuntime().addShutdownHook(Thread {
        logger.info("Shutting down bot gracefully...")
        scheduler.stop()
        clientFactory.close()
        DatabaseManager.close()
        logger.info("Bot shutdown complete")
    })

    bot.run()
    scheduler.start()

    bot.telegramBot.getMe().fold(
        { botUser ->
            logger.info("✅ Bot authenticated successfully!")
            logger.info("📱 Bot username: @${botUser.username}")
            logger.info("🤖 Bot name: ${botUser.firstName}")
            logger.info("🎯 Bot is running and ready to accept messages...")
            logger.info("💡 Send /start to begin")
        },
        { error ->
            logger.error("❌ Failed to authenticate bot: $error")
            logger.error("Please check your BOT_TOKEN environment variable")
        }
    )
}