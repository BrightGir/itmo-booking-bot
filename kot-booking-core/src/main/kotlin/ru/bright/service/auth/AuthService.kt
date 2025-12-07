package ru.bright.service.auth

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

interface AuthService<US : BaseUserSession> {

    suspend fun authenticate(userState: UserState<US>, userChatId: Long, dataString: String): Result<US>

    suspend fun validateSession(withSave: Boolean = false, userState: UserState<US>, userChatId: Long): Result<US>

    suspend fun logout(userState: UserState<US>, userChatId: Long) : Result<US>
}