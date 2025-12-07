package ru.bright.service.auth

import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.defaults.InMemoryStateRepository

class InMemoryStateRepositoryTest {

    private lateinit var repository: InMemoryStateRepository<TestUserSession>

    @BeforeEach
    fun setup() {
        repository = InMemoryStateRepository()
    }

    @Test
    fun `should return default state for new user`() = runTest {
        val userChatId = 123L

        val state = repository.find(userChatId)

        assertEquals(StateType.None, state.stateType)
    }

    @Test
    fun `should save and retrieve user state`() = runTest {
        val userChatId = 456L
        val session = TestUserSession(10)
        val expectedState = UserState(StateType.WaitingLogin, session)

        repository.save(userChatId, expectedState)
        val actualState = repository.find(userChatId)

        assertEquals(expectedState, actualState)
    }

    @Test
    fun `should update existing user state`() = runTest {
        val userChatId = 789L
        val initialState = UserState(StateType.None, TestUserSession(1))
        val updatedState = UserState(StateType.BookCommand, TestUserSession(2, true))

        repository.save(userChatId, initialState)
        repository.save(userChatId, updatedState)
        val actualState = repository.find(userChatId)

        assertEquals(updatedState, actualState)
    }

    @Test
    fun `should handle multiple users independently`() = runTest {
        val user1Id = 100L
        val user2Id = 200L
        val state1 = UserState(StateType.LoginCommand, TestUserSession(1))
        val state2 = UserState(StateType.BookingsCommand, TestUserSession(2))

        repository.save(user1Id, state1)
        repository.save(user2Id, state2)

        assertEquals(state1, repository.find(user1Id))
        assertEquals(state2, repository.find(user2Id))
    }

    @Test
    fun `should overwrite state when saving multiple times for same user`() = runTest {
        val userChatId = 555L
        val firstState = UserState(StateType.StartCommand, TestUserSession(1))
        val secondState = UserState(StateType.ShowCommand, TestUserSession(2))
        val thirdState = UserState(StateType.None, TestUserSession(3))

        repository.save(userChatId, firstState)
        repository.save(userChatId, secondState)
        repository.save(userChatId, thirdState)

        assertEquals(thirdState, repository.find(userChatId))
    }
}
