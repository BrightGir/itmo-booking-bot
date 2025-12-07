package ru.bright.service.defaults

import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.auth.UserStateRepository
import java.util.concurrent.ConcurrentHashMap

class InMemoryStateRepository<US : BaseUserSession>() : UserStateRepository<US> {

    private val storage = ConcurrentHashMap<Long, UserState<US>>()

    override suspend fun find(userChatId: Long): UserState<US> {
        return storage.getOrDefault(userChatId, UserState(stateType = StateType.None))
    }

    override suspend fun save(userChatId: Long, state: UserState<US>) {
        storage[userChatId] = state
    }
}