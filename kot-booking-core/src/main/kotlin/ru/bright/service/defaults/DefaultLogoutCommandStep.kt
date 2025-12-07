package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.service.auth.AuthService
import ru.bright.service.dialog.AbstractStep
import ru.bright.model.UserState
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultLogoutCommandStep<US : BaseUserSession>(messageProvider: MessageProvider,
                                                    val authService: AuthService<US>
) : AbstractStep<US>(messageProvider) {
    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        return authService.logout(userState, userChatId).fold(
            onSuccess = {
            buildSuccessStepWithMessageAndStateNone(userState.copy(userSession = it), messageProvider.getMessage(MessageKeys.LOGOUT_SUCCESS))
        }, onFailure = {
            buildFailedStepWithMessageAndStateNone(userState, it.message ?: messageProvider.getMessage(MessageKeys.LOGOUT_FAILED) )
        })
    }

}