package ru.bright.service.defaults

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultStartCommandStepTest {

    private val messageProvider: MessageProvider = mockk()
    private lateinit var step: DefaultStartCommandStep<TestUserSession>

    @BeforeEach
    fun setup() {
        step = DefaultStartCommandStep(messageProvider)
        every { messageProvider.getMessage(MessageKeys.START_MESSAGE) } returns "Welcome to the bot!"
    }

    @Test
    fun `should return success with start message and None state`() = runTest {
        val userState = UserState<TestUserSession>()
        val userChatId = 12345L

        val result = step.process(userChatId, userState, "/start")

        assert(result is StepResult.Success)
        val success = result as StepResult.Success
        assertEquals(StateType.None, success.newState.stateType)
        assertEquals("Welcome to the bot!", success.messageToUser)
    }

    @Test
    fun `should work with authenticated user`() = runTest {
        val session = TestUserSession(100, true)
        val userState = UserState(StateType.StartCommand, session)

        val result = step.process(555L, userState, "any message")

        assert(result is StepResult.Success)
        val success = result as StepResult.Success
        assertEquals(StateType.None, success.newState.stateType)
        assertEquals(session, success.newState.userSession)
    }

    @Test
    fun `should reset state to None regardless of previous state`() = runTest {
        val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)

        val result = step.process(777L, userState, "start")

        assert(result is StepResult.Success)
        assertEquals(StateType.None, (result as StepResult.Success).newState.stateType)
    }
}
