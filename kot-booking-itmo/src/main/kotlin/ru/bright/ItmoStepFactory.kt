package ru.bright

import com.github.kotlintelegrambot.Bot
import ru.bright.model.TimeSlot
import ru.bright.model.UserSession
import ru.bright.security.RateLimiter
import ru.bright.service.BookService
import ru.bright.service.RateLimitedLoginStep
import ru.bright.service.auth.AuthService
import ru.bright.service.defaults.DefaultShowResultsStep
import ru.bright.service.defaults.DefaultStepFactory
import ru.bright.service.defaults.LoadingStepDecorator
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.messages.MessageProvider
import ru.bright.service.render.PaginationPresenter

class ItmoStepFactory(messageProvider: MessageProvider,
                      authService: AuthService<UserSession>,
                      bookService: BookService<UserSession>,
                      private val resultsPresenter: PaginationPresenter<UserSession, TimeSlot>,
                      private val bookingsPresenter: PaginationPresenter<UserSession, TimeSlot>
) : DefaultStepFactory<UserSession>(messageProvider, authService, bookService) {

    private var _itmoBot: Bot? = null
    var itmoBot: Bot
        get() = _itmoBot ?: throw IllegalStateException("Bot not initialized. Call setBot() first.")
        set(value) { _itmoBot = value }

    private val rateLimiter = RateLimiter()

    override fun getLoginWaitingStateHandler(): AbstractStep<UserSession> {
        return RateLimitedLoginStep(messageProvider, authService, rateLimiter)
    }

    override fun getShowCommandStateHandler(): AbstractStep<UserSession> {
        val defaultStep = DefaultShowResultsStep<UserSession, TimeSlot>(messageProvider, resultsPresenter)
        val step = LoadingStepDecorator<UserSession>(
            bot = itmoBot,
            innerStep = defaultStep,
            loadingText = "Загрузка слотов..."
        )
        return step
    }

    override fun getBookingsCommandStateHandler(): AbstractStep<UserSession> {
        return DefaultShowResultsStep<UserSession, TimeSlot>(messageProvider, bookingsPresenter)
    }
}