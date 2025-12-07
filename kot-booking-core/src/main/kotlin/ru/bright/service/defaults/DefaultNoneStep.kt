package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult
import ru.bright.model.UserState
import ru.bright.service.messages.MessageProvider

class DefaultNoneStep<US : BaseUserSession>(messageProvider: MessageProvider) : AbstractStep<US>(messageProvider) {

    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        return StepResult.Success(userState, null)
    }
}