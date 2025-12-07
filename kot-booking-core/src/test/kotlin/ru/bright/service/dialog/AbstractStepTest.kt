package ru.bright.service.dialog

import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.messages.MessageProvider

class TestStep(messageProvider: MessageProvider) : AbstractStep<TestUserSession>(messageProvider) {
    override suspend fun process(userChatId: Long, userState: UserState<TestUserSession>, clientMessage: String): StepResult<TestUserSession> {
        return StepResult.Success(userState, null)
    }
}

class AbstractStepTest {

    private val messageProvider: MessageProvider = mockk()
    private lateinit var step: TestStep

    @BeforeEach
    fun setup() {
        step = TestStep(messageProvider)
    }

    @Nested
    inner class BuildSuccessStepWithKeyAndStateNone {

        @Test
        fun `should create success result with message from key`() {
            val session = TestUserSession(1, true)
            val userState = UserState(StateType.BookCommand, session)
            every { messageProvider.getMessage("test.key") } returns "Test message"

            val result = step.buildSuccessStepWithKeyAndStateNone(userState, "test.key")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.None, success.newState.stateType)
            assertEquals("Test message", success.messageToUser)
            assertEquals(session, success.newState.userSession)
        }

        @Test
        fun `should preserve user session`() {
            val session = TestUserSession(10, false)
            val userState = UserState(StateType.LoginCommand, session)
            every { messageProvider.getMessage("key") } returns "message"

            val result = step.buildSuccessStepWithKeyAndStateNone(userState, "key")

            assertEquals(session, (result as StepResult.Success).newState.userSession)
        }
    }

    @Nested
    inner class BuildSuccessStepWithMessageAndStateNone {

        @Test
        fun `should create success result with direct message`() {
            val userState = UserState<TestUserSession>(stateType = StateType.ShowCommand)

            val result = step.buildSuccessStepWithMessageAndStateNone(userState, "Direct message")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.None, success.newState.stateType)
            assertEquals("Direct message", success.messageToUser)
        }

        @Test
        fun `should work with null session`() {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin, userSession = null)

            val result = step.buildSuccessStepWithMessageAndStateNone(userState, "Hello")

            assert(result is StepResult.Success)
            assertNull((result as StepResult.Success).newState.userSession)
        }
    }

    @Nested
    inner class BuildFailedStepWithMessageAndStateNone {

        @Test
        fun `should create fail result with error message`() {
            val session = TestUserSession(20, true)
            val userState = UserState(StateType.BookingsCommand, session)

            val result = step.buildFailedStepWithMessageAndStateNone(userState, "Error occurred")

            assert(result is StepResult.Fail)
            val fail = result as StepResult.Fail
            assertEquals(StateType.None, fail.newState?.stateType)
            assertEquals("Error occurred", fail.errorMessage)
            assertEquals(session, fail.newState?.userSession)
        }

        @Test
        fun `should reset state to None on failure`() {
            val userState = UserState<TestUserSession>(stateType = StateType.DelBookCommand)

            val result = step.buildFailedStepWithMessageAndStateNone(userState, "Failed")

            assert(result is StepResult.Fail)
            assertEquals(StateType.None, (result as StepResult.Fail).newState?.stateType)
        }
    }

    @Nested
    inner class HasAuth {

        @Test
        fun `should return true when user session is authenticated`() {
            val session = TestUserSession(30, isAuthenticated = true)
            val userState = UserState(StateType.None, session)

            val hasAuth = step.hasAuth(userState)

            assertTrue(hasAuth)
        }

        @Test
        fun `should return false when user session is not authenticated`() {
            val session = TestUserSession(40, isAuthenticated = false)
            val userState = UserState(StateType.None, session)

            val hasAuth = step.hasAuth(userState)

            assertFalse(hasAuth)
        }

        @Test
        fun `should return false when user session is null`() {
            val userState = UserState<TestUserSession>(stateType = StateType.None, userSession = null)

            val hasAuth = step.hasAuth(userState)

            assertFalse(hasAuth)
        }
    }
}
