package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.render.PaginationPresenter
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultShowResultsStep<US: BaseUserSession, T>(messageProvider : MessageProvider,
                                                     private val renderHandler: PaginationPresenter<US, T>
) : AbstractStep<US>(messageProvider) {

    override suspend fun process(userChatId: Long, userState: UserState<US>, clientMessage: String): StepResult<US> {
        val splitted = clientMessage.split(" ")
        val (text, keyboard) =
            if(splitted.size == 1) renderHandler.renderPage(userState, 0)
            else renderHandler.renderPage(userState, 0, *(splitted.drop(1).toTypedArray()))
        if(userState.userSession == null || !userState.userSession.isAuthenticated) {
            return StepResult.Success(userState, messageProvider.getMessage(MessageKeys.NEED_LOGIN))
        }
        return StepResult.Success(userState, text, keyboard)
    }




}