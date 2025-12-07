package ru.bright.service.dialog

import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.messages.MessageProvider

abstract class AbstractStep<US : BaseUserSession>(val messageProvider: MessageProvider) {

    abstract suspend fun process(userChatId: Long, userState: UserState<US>, clientMessage: String) : StepResult<US>


    fun buildSuccessStepWithKeyAndStateNone(userState: UserState<US>, messageKey: String) : StepResult<US> {
        return StepResult.Success(userState.copy(stateType =  StateType.None),
            messageProvider.getMessage(messageKey))
    }

    fun buildSuccessStepWithMessageAndStateNone(userState: UserState<US>, message: String) : StepResult<US> {
        return StepResult.Success(userState.copy(stateType = StateType.None), message)
    }

    fun buildFailedStepWithMessageAndStateNone(userState: UserState<US>, message: String) : StepResult<US> {
        return StepResult.Fail(userState.copy(stateType = StateType.None), message)
    }


    fun hasAuth(userState: UserState<US>) : Boolean {
        return userState.userSession?.isAuthenticated ?: false
    }


}