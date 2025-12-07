package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.dialog.AbstractStep
import ru.bright.model.StateType
import ru.bright.service.dialog.StepResult
import ru.bright.model.UserState
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultLoginCommandStep<US : BaseUserSession>(messageProvider: MessageProvider) : AbstractStep<US>(messageProvider) {

    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        if(userState.userSession?.isAuthenticated == true)
            return StepResult.Success(userState.copy(stateType =  StateType.None),
                messageProvider.getMessage(MessageKeys.ALREADY_AUTHENTICATED))

        return StepResult.Success(userState.copy(stateType = StateType.WaitingLogin),
            messageProvider.getMessage(MessageKeys.LOGIN_INSTRUCTION_MESSAGE))
    }

}