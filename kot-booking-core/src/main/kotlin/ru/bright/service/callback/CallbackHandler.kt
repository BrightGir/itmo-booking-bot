package ru.bright.service.callback

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.CallbackQuery
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

interface CallbackHandler<US : BaseUserSession> {

    val prefix: String

    fun canHandle(data: String): Boolean {
        return data.startsWith(prefix)
    }

    suspend fun handle(userState: UserState<US>, bot: Bot, callbackQuery: CallbackQuery)
}