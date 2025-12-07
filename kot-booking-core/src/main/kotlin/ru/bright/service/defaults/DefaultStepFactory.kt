package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.BookService
import ru.bright.service.auth.AuthService
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepFactory
import ru.bright.service.messages.MessageProvider

abstract class DefaultStepFactory<US : BaseUserSession>(messageProvider: MessageProvider,
                                                        authService: AuthService<US>,
                                                        private val bookService: BookService<US>) : StepFactory<US>(messageProvider, authService) {

    override fun getNoneStateHandler(): AbstractStep<US> = DefaultNoneStep(messageProvider)

    override fun getLoginCommandStateHandler(): AbstractStep<US> = DefaultLoginCommandStep(messageProvider)

    override fun getLoginWaitingStateHandler(): AbstractStep<US> = DefaultLoginWaitingStep(messageProvider, authService)

    override fun getStartCommandStateHandler(): AbstractStep<US> = DefaultStartCommandStep(messageProvider)

    override fun getUserCommandStateHandler(): AbstractStep<US> = DefaultUserCommandStep(messageProvider)

    override fun getLogoutCommandStateHandler(): AbstractStep<US> = DefaultLogoutCommandStep(messageProvider, authService)

    override fun getBookCommandStateHandler(): AbstractStep<US> = DefaultBookCommandStep(messageProvider, bookService)

    override fun getDelBookCommandStateHandler(): AbstractStep<US> = DefaultDelBookCommandStep(messageProvider, bookService)

    abstract override fun getShowCommandStateHandler(): AbstractStep<US>

    abstract override fun getBookingsCommandStateHandler(): AbstractStep<US>

}