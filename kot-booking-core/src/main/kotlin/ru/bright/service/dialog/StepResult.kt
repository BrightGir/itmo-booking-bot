package ru.bright.service.dialog

import com.github.kotlintelegrambot.entities.ReplyMarkup
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

sealed class StepResult<US : BaseUserSession> {

    data class Success<US : BaseUserSession>(val newState: UserState<US>,
                                             val messageToUser: String?,
                                             val keyboard: ReplyMarkup? = null) : StepResult<US>()

    data class Fail<US : BaseUserSession>(val newState: UserState<US>?, val errorMessage: String) : StepResult<US>()

}