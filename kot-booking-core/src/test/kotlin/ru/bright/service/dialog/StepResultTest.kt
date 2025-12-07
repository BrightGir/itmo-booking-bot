package ru.bright.service.dialog

import com.github.kotlintelegrambot.entities.ReplyMarkup
import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState

class StepResultTest {

    @Nested
    inner class SuccessResult {

        @Test
        fun `should create success result with all parameters`() {
            val session = TestUserSession(100, true)
            val newState = UserState(StateType.None, session)
            val keyboard: ReplyMarkup = mockk()

            val result = StepResult.Success(newState, "Success message", keyboard)

            assertEquals(newState, result.newState)
            assertEquals("Success message", result.messageToUser)
            assertEquals(keyboard, result.keyboard)
        }

        @Test
        fun `should create success result without keyboard`() {
            val newState = UserState<TestUserSession>(stateType = StateType.BookCommand)

            val result = StepResult.Success(newState, "Done")

            assertEquals(newState, result.newState)
            assertEquals("Done", result.messageToUser)
            assertNull(result.keyboard)
        }

        @Test
        fun `should create success result with null message`() {
            val newState = UserState<TestUserSession>(stateType = StateType.None)

            val result = StepResult.Success(newState, null)

            assertEquals(newState, result.newState)
            assertNull(result.messageToUser)
        }

        @Test
        fun `should allow success with authenticated session`() {
            val session = TestUserSession(200, isAuthenticated = true)
            val newState = UserState(StateType.ShowCommand, session)

            val result = StepResult.Success(newState, "Authenticated", null)

            assertEquals(true, result.newState.userSession?.isAuthenticated)
        }
    }

    @Nested
    inner class FailResult {

        @Test
        fun `should create fail result with state and error message`() {
            val errorState = UserState<TestUserSession>(stateType = StateType.None)

            val result = StepResult.Fail(errorState, "Something went wrong")

            assertEquals(errorState, result.newState)
            assertEquals("Something went wrong", result.errorMessage)
        }

        @Test
        fun `should create fail result without state`() {
            val result = StepResult.Fail<TestUserSession>(null, "Critical error")

            assertNull(result.newState)
            assertEquals("Critical error", result.errorMessage)
        }

        @Test
        fun `should preserve session in fail state`() {
            val session = TestUserSession(300, false)
            val errorState = UserState(StateType.WaitingLogin, session)

            val result = StepResult.Fail(errorState, "Login failed")

            assertEquals(session, result.newState?.userSession)
        }

        @Test
        fun `should allow empty error message`() {
            val errorState = UserState<TestUserSession>(stateType = StateType.None)

            val result = StepResult.Fail(errorState, "")

            assertEquals("", result.errorMessage)
        }
    }

    @Nested
    inner class TypeDistinction {

        @Test
        fun `should distinguish between Success and Fail types`() {
            val state = UserState<TestUserSession>(stateType = StateType.None)
            val successResult: StepResult<TestUserSession> = StepResult.Success(state, "OK")
            val failResult: StepResult<TestUserSession> = StepResult.Fail(state, "Error")

            assert(successResult is StepResult.Success)
            assert(failResult is StepResult.Fail)
        }

        @Test
        fun `should handle success and fail results polymorphically`() {
            val state = UserState<TestUserSession>(stateType = StateType.None)
            val results: List<StepResult<TestUserSession>> = listOf(
                StepResult.Success(state, "Success"),
                StepResult.Fail(state, "Fail")
            )

            assertEquals(2, results.size)
            assert(results[0] is StepResult.Success)
            assert(results[1] is StepResult.Fail)
        }
    }
}
