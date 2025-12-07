package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession

class UserStateTest {

    @Test
    fun `should create default state with None type and null session`() {
        val state = UserState<TestUserSession>()

        assertEquals(StateType.None, state.stateType)
        assertNull(state.userSession)
    }

    @Test
    fun `should create state with specified type and session`() {
        val session = TestUserSession(123, true)
        val state = UserState(StateType.WaitingLogin, session)

        assertEquals(StateType.WaitingLogin, state.stateType)
        assertEquals(session, state.userSession)
    }

    @Test
    fun `should copy state with new type`() {
        val session = TestUserSession(456, false)
        val originalState = UserState(StateType.None, session)

        val newState = originalState.copy(stateType = StateType.BookCommand)

        assertEquals(StateType.BookCommand, newState.stateType)
        assertEquals(session, newState.userSession)
    }

    @Test
    fun `should copy state with new session`() {
        val oldSession = TestUserSession(1)
        val newSession = TestUserSession(2)
        val originalState = UserState(StateType.StartCommand, oldSession)

        val updatedState = originalState.copy(userSession = newSession)

        assertEquals(StateType.StartCommand, updatedState.stateType)
        assertEquals(newSession, updatedState.userSession)
    }

    @Test
    fun `should handle all state types`() {
        val types = listOf(
            StateType.None,
            StateType.LoginCommand,
            StateType.StartCommand,
            StateType.ShowCommand,
            StateType.BookCommand,
            StateType.DelBookCommand,
            StateType.BookingsCommand,
            StateType.LogoutCommand,
            StateType.UserCommand,
            StateType.WaitingLogin
        )

        types.forEach { type ->
            val state = UserState<TestUserSession>(stateType = type)
            assertEquals(type, state.stateType)
        }
    }
}
