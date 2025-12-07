package ru.bright.service.defaults

import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageProvider

class DefaultNoneStepTest {

    private val messageProvider: MessageProvider = mockk()
    private lateinit var step: DefaultNoneStep<TestUserSession>

    @BeforeEach
    fun setup() {
        step = DefaultNoneStep(messageProvider)
    }

    @Test
    fun `should return success with no message and unchanged state`() = runTest {
        val userState = UserState<TestUserSession>()

        val result = step.process(123L, userState, "any message")

        assert(result is StepResult.Success)
        val success = result as StepResult.Success
        assertEquals(userState, success.newState)
        assertNull(success.messageToUser)
    }

    @Test
    fun `should preserve user session when present`() = runTest {
        val session = TestUserSession(42)
        val userState = UserState(StateType.None, session)

        val result = step.process(456L, userState, "test input")

        assert(result is StepResult.Success)
        val success = result as StepResult.Success
        assertEquals(session, success.newState.userSession)
        assertEquals(StateType.None, success.newState.stateType)
    }

    @Test
    fun `should work with any state type`() = runTest {
        val userState = UserState<TestUserSession>(stateType = StateType.BookCommand)

        val result = step.process(789L, userState, "")

        assert(result is StepResult.Success)
        assertEquals(StateType.BookCommand, (result as StepResult.Success).newState.stateType)
    }

    @Test
    fun `should not send message to user`() = runTest {
        val userState = UserState(StateType.None, TestUserSession(99))

        val result = step.process(111L, userState, "hello")

        assert(result is StepResult.Success)
        assertNull((result as StepResult.Success).messageToUser)
    }
}
