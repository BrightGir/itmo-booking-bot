package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.auth.AuthService
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult
import ru.bright.model.UserState
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

open class DefaultLoginWaitingStep<US : BaseUserSession>(messageProvider: MessageProvider,
                                                         private val authService: AuthService<US>) : AbstractStep<US>(messageProvider) {
    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        return authService.authenticate(userState, userChatId, clientMessage).fold(onSuccess = {
            if(!it.isAuthenticated) return@fold buildSuccessStepWithKeyAndStateNone(userState, MessageKeys.AUTH_FAILED)
            val newUserState = userState.copy(
                userSession = it
            )
            buildSuccessStepWithKeyAndStateNone(newUserState, MessageKeys.AUTH_SUCCESS)
        }, onFailure = {
            buildSuccessStepWithMessageAndStateNone(userState, it.message ?:
            messageProvider.getMessage(MessageKeys.AUTH_FAILED))
        })
    }

}