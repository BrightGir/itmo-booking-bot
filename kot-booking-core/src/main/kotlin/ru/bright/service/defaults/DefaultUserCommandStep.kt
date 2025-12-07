package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultUserCommandStep<US : BaseUserSession>(messageProvider: MessageProvider) : AbstractStep<US>(messageProvider) {

    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        if(!hasAuth(userState)) {
            return buildSuccessStepWithKeyAndStateNone(userState, MessageKeys.NEED_LOGIN)
        }
        return buildSuccessStepWithMessageAndStateNone(userState, userState.userSession!!.displayInfo)
    }
}