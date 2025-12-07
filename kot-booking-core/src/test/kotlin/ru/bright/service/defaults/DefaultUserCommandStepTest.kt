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

class DefaultUserCommandStepTest {

    private val messageProvider: MessageProvider = mockk()
    private lateinit var step: DefaultUserCommandStep<TestUserSession>

    @BeforeEach
    fun setup() {
        step = DefaultUserCommandStep(messageProvider)
        every { messageProvider.getMessage(MessageKeys.NEED_LOGIN) } returns "Please login first"
    }

    @Nested
    inner class WhenUserAuthenticated {

        @Test
        fun `should return user display info`() = runTest {
            val session = TestUserSession(100, isAuthenticated = true)
            val userState = UserState(StateType.UserCommand, session)

            val result = step.process(123L, userState, "/user")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(session.displayInfo, success.messageToUser)
            assertEquals(StateType.None, success.newState.stateType)
        }

        @Test
        fun `should preserve user session in new state`() = runTest {
            val session = TestUserSession(200, isAuthenticated = true)
            val userState = UserState(StateType.UserCommand, session)

            val result = step.process(456L, userState, "user info")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(session, success.newState.userSession)
        }

        @Test
        fun `should reset state to None`() = runTest {
            val session = TestUserSession(300, isAuthenticated = true)
            val userState = UserState(StateType.UserCommand, session)

            val result = step.process(789L, userState, "/user")

            assert(result is StepResult.Success)
            assertEquals(StateType.None, (result as StepResult.Success).newState.stateType)
        }
    }

    @Nested
    inner class WhenUserNotAuthenticated {

        @Test
        fun `should return need login message when session is null`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.UserCommand, userSession = null)

            val result = step.process(111L, userState, "/user")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals("Please login first", success.messageToUser)
            assertEquals(StateType.None, success.newState.stateType)
        }

        @Test
        fun `should return need login message when user is not authenticated`() = runTest {
            val session = TestUserSession(400, isAuthenticated = false)
            val userState = UserState(StateType.UserCommand, session)

            val result = step.process(222L, userState, "/user")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals("Please login first", success.messageToUser)
        }

        @Test
        fun `should keep unauthenticated session in state`() = runTest {
            val session = TestUserSession(500, isAuthenticated = false)
            val userState = UserState(StateType.UserCommand, session)

            val result = step.process(333L, userState, "/user")

            assert(result is StepResult.Success)
            assertEquals(session, (result as StepResult.Success).newState.userSession)
        }
    }
}
