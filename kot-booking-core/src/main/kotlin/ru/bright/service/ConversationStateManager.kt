package ru.bright.service

import com.github.kotlintelegrambot.entities.ReplyMarkup
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.service.dialog.StepFactory
import ru.bright.service.dialog.StepResult
import ru.bright.model.UserState
import ru.bright.service.auth.UserStateRepository

class ConversationStateManager<US: BaseUserSession>(private val stepFactory: StepFactory<US>,
                                                    private val userStateRepository: UserStateRepository<US>) {

    data class ConversationResult (
        val text: String?,
        val keyboard: ReplyMarkup? = null
    )

    private val locks = Array(128) { Mutex() }

    private fun getLock(userChatId: Long): Mutex {
        val index = kotlin.math.abs((userChatId % locks.size).toInt())
        return locks[index]
    }

    suspend fun getState(userChatId: Long): UserState<US> {
        return userStateRepository.find(userChatId) ?: UserState()
    }

    private suspend fun saveState(userChatId: Long, newUserState: UserState<US>) {
        userStateRepository.save(userChatId, newUserState)
    }

    suspend fun setStateType(userChatId: Long, stateType: StateType) {
        getLock(userChatId).withLock {
            val curState = getState(userChatId)
            val updatedState = curState.copy(stateType = stateType)
            saveState(userChatId, updatedState)
        }
    }

    suspend fun processState(userChatId: Long, clientMessage: String) : ConversationResult {
        getLock(userChatId).withLock {
            val userState = getState(userChatId)
            val step = stepFactory.getStepForState(userState)
            return when (val stepResult = step.process(userChatId, userState, clientMessage)) {
                is StepResult.Success -> {
                    saveState(userChatId, stepResult.newState)
                    ConversationResult(
                        text = stepResult.messageToUser,
                        keyboard = stepResult.keyboard
                    )
                }

                is StepResult.Fail -> {
                    stepResult.newState?.let {
                        saveState(userChatId, it)
                    }
                    ConversationResult(
                        text = stepResult.errorMessage,
                        keyboard = null
                    )
                }
            }
        }
    }
}
