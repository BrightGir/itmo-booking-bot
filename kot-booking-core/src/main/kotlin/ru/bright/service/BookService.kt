package ru.bright.service

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

interface BookService<US : BaseUserSession> {

    suspend fun book(userState: UserState<US>, userChatId: Long, dataId: Long): Result<String>

    suspend fun deleteBook(userState: UserState<US>, userChatId: Long, dataId: Long): Result<String>
}