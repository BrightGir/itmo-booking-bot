package ru.bright.service.defaults

import io.mockk.coEvery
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
import ru.bright.service.auth.AuthService
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class DefaultLoginWaitingStepTest {

    private val messageProvider: MessageProvider = mockk()
    private val authService: AuthService<TestUserSession> = mockk()
    private lateinit var step: DefaultLoginWaitingStep<TestUserSession>

    private val USER_ID = 12345L

    @BeforeEach
    fun setup() {
        step = DefaultLoginWaitingStep(messageProvider, authService)
        every { messageProvider.getMessage(MessageKeys.AUTH_SUCCESS) } returns "Authentication successful"
        every { messageProvider.getMessage(MessageKeys.AUTH_FAILED) } returns "Authentication failed"
    }

    @Nested
    inner class SuccessfulAuthentication {

        @Test
        fun `should return success message when authentication succeeds`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)
            val authenticatedSession = TestUserSession(100, isAuthenticated = true)

            coEvery { authService.authenticate(userState, USER_ID, "credentials") } returns Result.success(authenticatedSession)

            val result = step.process(USER_ID, userState, "credentials")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.None, success.newState.stateType)
            assertEquals("Authentication successful", success.messageToUser)
            assertEquals(authenticatedSession, success.newState.userSession)
        }

        @Test
        fun `should update user state with authenticated session`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)
            val authenticatedSession = TestUserSession(200, isAuthenticated = true)

            coEvery { authService.authenticate(userState, USER_ID, "password123") } returns Result.success(authenticatedSession)

            val result = step.process(USER_ID, userState, "password123")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(true, success.newState.userSession?.isAuthenticated)
        }
    }

    @Nested
    inner class FailedAuthentication {

        @Test
        fun `should return failure message when auth service returns unauthenticated session`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)
            val unauthenticatedSession = TestUserSession(300, isAuthenticated = false)

            coEvery { authService.authenticate(userState, USER_ID, "wrong_creds") } returns Result.success(unauthenticatedSession)

            val result = step.process(USER_ID, userState, "wrong_creds")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals("Authentication failed", success.messageToUser)
        }

        @Test
        fun `should return error message when authentication throws exception`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)

            coEvery { authService.authenticate(userState, USER_ID, "bad_input") } returns Result.failure(Exception("Invalid credentials"))

            val result = step.process(USER_ID, userState, "bad_input")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals("Invalid credentials", success.messageToUser)
            assertEquals(StateType.None, success.newState.stateType)
        }

        @Test
        fun `should use default message when exception message is null`() = runTest {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)

            coEvery { authService.authenticate(userState, USER_ID, "test") } returns Result.failure(Exception())

            val result = step.process(USER_ID, userState, "test")

            assert(result is StepResult.Success)
            assertEquals("Authentication failed", (result as StepResult.Success).messageToUser)
        }

        @Test
        fun `should not update user session when authentication fails`() = runTest {
            val originalSession = TestUserSession(50, false)
            val userState = UserState(StateType.WaitingLogin, originalSession)

            coEvery { authService.authenticate(userState, USER_ID, "fail") } returns Result.failure(Exception("Network error"))

            val result = step.process(USER_ID, userState, "fail")

            assert(result is StepResult.Success)
            assertEquals(originalSession, (result as StepResult.Success).newState.userSession)
        }
    }
}
