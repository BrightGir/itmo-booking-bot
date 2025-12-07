package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.dialog.AbstractStep
import ru.bright.model.StateType
import ru.bright.service.dialog.StepResult
import ru.bright.model.UserState
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultStartCommandStep<US : BaseUserSession>(messageProvider: MessageProvider) : AbstractStep<US>(messageProvider) {

    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> =
        StepResult.Success(userState.copy(stateType = StateType.None),
            messageProvider.getMessage(MessageKeys.START_MESSAGE))
}