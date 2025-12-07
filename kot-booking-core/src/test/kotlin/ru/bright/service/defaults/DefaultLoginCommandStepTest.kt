package ru.bright.service.defaults

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultLoginCommandStepTest {

    private val messageProvider: MessageProvider = mockk()
    private lateinit var step: DefaultLoginCommandStep<TestUserSession>

    @BeforeEach
    fun setup() {
        step = DefaultLoginCommandStep(messageProvider)
        every { messageProvider.getMessage(MessageKeys.LOGIN_INSTRUCTION_MESSAGE) } returns "Please send your credentials"
        every { messageProvider.getMessage(MessageKeys.ALREADY_AUTHENTICATED) } returns "You are already logged in"
    }

    @Nested
    inner class WhenUserNotAuthenticated {

        @Test
        fun `should transition to WaitingLogin state and return login instructions`() = runTest {
            val userState = UserState<TestUserSession>()

            val result = step.process(123L, userState, "/login")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.WaitingLogin, success.newState.stateType)
            assertEquals("Please send your credentials", success.messageToUser)
        }

        @Test
        fun `should work with unauthenticated session`() = runTest {
            val session = TestUserSession(10, isAuthenticated = false)
            val userState = UserState(StateType.None, session)

            val result = step.process(456L, userState, "/login")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.WaitingLogin, success.newState.stateType)
        }

        @Test
        fun `should work when session is null`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.LoginCommand, userSession = null)

            val result = step.process(789L, userState, "login")

            assert(result is StepResult.Success)
            assertEquals(StateType.WaitingLogin, (result as StepResult.Success).newState.stateType)
        }
    }

    @Nested
    inner class WhenUserAuthenticated {

        @Test
        fun `should return already authenticated message and keep None state`() = runTest {
            val session = TestUserSession(20, isAuthenticated = true)
            val userState = UserState(StateType.LoginCommand, session)

            val result = step.process(999L, userState, "/login")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.None, success.newState.stateType)
            assertEquals("You are already logged in", success.messageToUser)
            assertEquals(session, success.newState.userSession)
        }

        @Test
        fun `should not change to WaitingLogin when already authenticated`() = runTest {
            val session = TestUserSession(30, isAuthenticated = true)
            val userState = UserState(StateType.None, session)

            val result = step.process(111L, userState, "login again")

            assert(result is StepResult.Success)
            assertEquals(StateType.None, (result as StepResult.Success).newState.stateType)
        }
    }
}
