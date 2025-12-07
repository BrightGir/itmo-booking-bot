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

class DefaultLogoutCommandStepTest {

    private val messageProvider: MessageProvider = mockk()
    private val authService: AuthService<TestUserSession> = mockk()
    private lateinit var step: DefaultLogoutCommandStep<TestUserSession>

    private val USER_ID = 12345L

    @BeforeEach
    fun setup() {
        step = DefaultLogoutCommandStep(messageProvider, authService)
        every { messageProvider.getMessage(MessageKeys.LOGOUT_SUCCESS) } returns "You have been logged out"
        every { messageProvider.getMessage(MessageKeys.LOGOUT_FAILED) } returns "Logout failed"
    }

    @Nested
    inner class SuccessfulLogout {

        @Test
        fun `should return success message when logout succeeds`() = runTest {
            val authenticatedSession = TestUserSession(1, isAuthenticated = true)
            val loggedOutSession = TestUserSession(1, isAuthenticated = false)
            val userState = UserState(StateType.LogoutCommand, authenticatedSession)

            coEvery { authService.logout(userState, USER_ID) } returns Result.success(loggedOutSession)

            val result = step.process(USER_ID, userState, "/logout")

            assert(result is StepResult.Success)
            val success = result as StepResult.Success
            assertEquals(StateType.None, success.newState.stateType)
            assertEquals("You have been logged out", success.messageToUser)
            assertEquals(loggedOutSession, success.newState.userSession)
        }

        @Test
        fun `should update session to logged out state`() = runTest {
            val authenticatedSession = TestUserSession(10, isAuthenticated = true)
            val loggedOutSession = TestUserSession(10, isAuthenticated = false)
            val userState = UserState(StateType.LogoutCommand, authenticatedSession)

            coEvery { authService.logout(userState, USER_ID) } returns Result.success(loggedOutSession)

            val result = step.process(USER_ID, userState, "logout")

            assert(result is StepResult.Success)
            assertEquals(false, (result as StepResult.Success).newState.userSession?.isAuthenticated)
        }
    }

    @Nested
    inner class FailedLogout {

        @Test
        fun `should return error message when logout fails`() = runTest {
            val userState = UserState<TestUserSession>(StateType.LogoutCommand, TestUserSession(5, true))

            coEvery { authService.logout(userState, USER_ID) } returns Result.failure(Exception("Network error"))

            val result = step.process(USER_ID, userState, "/logout")

            assert(result is StepResult.Fail)
            val fail = result as StepResult.Fail
            assertEquals("Network error", fail.errorMessage)
            assertEquals(StateType.None, fail.newState?.stateType)
        }

        @Test
        fun `should use default message when exception message is null`() = runTest {
            val userState = UserState<TestUserSession>(StateType.LogoutCommand)

            coEvery { authService.logout(userState, USER_ID) } returns Result.failure(Exception())

            val result = step.process(USER_ID, userState, "logout")

            assert(result is StepResult.Fail)
            assertEquals("Logout failed", (result as StepResult.Fail).errorMessage)
        }

        @Test
        fun `should keep original user state when logout fails`() = runTest {
            val session = TestUserSession(20, true)
            val userState = UserState(StateType.LogoutCommand, session)

            coEvery { authService.logout(userState, USER_ID) } returns Result.failure(Exception("Server unavailable"))

            val result = step.process(USER_ID, userState, "/logout")

            assert(result is StepResult.Fail)
            assertEquals(session, (result as StepResult.Fail).newState?.userSession)
        }
    }
}
