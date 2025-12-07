package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.BookService
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultDelBookCommandStep<US : BaseUserSession>(messageProvider: MessageProvider,
                                                   private val bookService: BookService<US>
) : AbstractStep<US>(messageProvider) {
    override suspend fun process(
        userChatId: Long,
        userState: UserState<US>,
        clientMessage: String
    ): StepResult<US> {
        if(!hasAuth(userState))
            return buildSuccessStepWithKeyAndStateNone(userState, MessageKeys.NEED_LOGIN)
        val messageSplit = clientMessage.trim().split(" ")
        if(messageSplit.size != 2) return buildSuccessStepWithKeyAndStateNone(userState, MessageKeys.DELBOOK_USAGE)
        val id = messageSplit[1].toLongOrNull() ?: return buildSuccessStepWithKeyAndStateNone(userState, MessageKeys.DELBOOK_USAGE)
        return bookService.deleteBook(userState, userChatId, id).fold(onSuccess = {
            buildSuccessStepWithMessageAndStateNone(userState, it)
        }, onFailure = {
            buildSuccessStepWithMessageAndStateNone(userState, it.message ?: "Error while delete booking")
        })
    }
}