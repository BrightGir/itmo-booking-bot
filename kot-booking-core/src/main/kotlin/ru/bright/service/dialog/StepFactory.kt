package ru.bright.service.dialog

import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.auth.AuthService
import ru.bright.service.messages.MessageProvider

abstract class StepFactory<US: BaseUserSession>(protected val messageProvider: MessageProvider,
                                                protected val authService: AuthService<US>) {

    fun getStepForState(userState: UserState<US>): AbstractStep<US> {
        return when (userState.stateType) {
            is StateType.None -> getNoneStateHandler()
            is StateType.LoginCommand -> getLoginCommandStateHandler()
            is StateType.StartCommand -> getStartCommandStateHandler()
            is StateType.LogoutCommand -> getLogoutCommandStateHandler()
            is StateType.WaitingLogin -> getLoginWaitingStateHandler()
            is StateType.ShowCommand -> getShowCommandStateHandler()
            is StateType.BookCommand -> getBookCommandStateHandler()
            is StateType.DelBookCommand -> getDelBookCommandStateHandler()
            is StateType.BookingsCommand -> getBookingsCommandStateHandler()
            is StateType.UserCommand -> getUserCommandStateHandler()
        }
    }

    abstract fun getNoneStateHandler() : AbstractStep<US>;

    abstract fun getLoginCommandStateHandler() : AbstractStep<US>

    abstract fun getLoginWaitingStateHandler() : AbstractStep<US>

    abstract fun getStartCommandStateHandler() : AbstractStep<US>

    abstract fun getLogoutCommandStateHandler() : AbstractStep<US>

    abstract fun getShowCommandStateHandler() : AbstractStep<US>

    abstract fun getBookCommandStateHandler() : AbstractStep<US>

    abstract fun getDelBookCommandStateHandler() : AbstractStep<US>

    abstract fun getBookingsCommandStateHandler() : AbstractStep<US>

    abstract fun getUserCommandStateHandler() : AbstractStep<US>



}