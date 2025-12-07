package ru.bright.service.auth

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

interface UserStateRepository<US: BaseUserSession> {

    suspend fun find(userChatId: Long): UserState<US>?

    suspend fun save(userChatId: Long, state: UserState<US>)

}