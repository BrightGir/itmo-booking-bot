package ru.bright.service

import com.github.kotlintelegrambot.entities.ReplyMarkup
import io.mockk.*
import kotlinx.coroutines.async
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.auth.UserStateRepository
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepFactory
import ru.bright.service.dialog.StepResult

data class TestUserSession(val id: Int) : BaseUserSession() {
    override val isAuthenticated: Boolean = false
    override val displayInfo: String = "Test Session $id"
}

class ConversationStateManagerTest {

    private val userStateRepository: UserStateRepository<TestUserSession> = mockk()
    private val stepFactory: StepFactory<TestUserSession> = mockk()
    private val mockStep: AbstractStep<TestUserSession> = mockk()

    private lateinit var manager: ConversationStateManager<TestUserSession>

    private val USER_ID = 12345L

    @BeforeEach
    fun setup() {
        clearAllMocks()
        manager = ConversationStateManager(stepFactory, userStateRepository)
        every { stepFactory.getStepForState(any()) } returns mockStep
        coEvery { userStateRepository.save(any(), any()) } just Runs
    }

    @Nested
    inner class GetState {

        @Test
        fun `should return default state when user is new`() = runTest {
            // Arrange
            coEvery { userStateRepository.find(USER_ID) } returns null

            // Act
            val actualState = manager.getState(USER_ID)

            // Assert
            assertEquals(UserState<TestUserSession>(), actualState)
        }

        @Test
        fun `should return current saved state for existing user`() = runTest {
            // Arrange
            val expectedState = UserState(stateType = StateType.WaitingLogin, userSession = TestUserSession(10))
            coEvery { userStateRepository.find(USER_ID) } returns expectedState

            // Act
            val actualState = manager.getState(USER_ID)

            // Assert
            assertEquals(expectedState, actualState)
        }
    }

    @Nested
    inner class SetStateType {

        @Test
        fun `should update state type and save it`() = runTest {
            // Arrange
            val initialState = UserState<TestUserSession>(stateType = StateType.None)
            val newType = StateType.WaitingLogin
            val expectedState = initialState.copy(stateType = newType)
            coEvery { userStateRepository.find(USER_ID) } returns initialState

            // Act
            manager.setStateType(USER_ID, newType)

            // Assert
            coVerify(exactly = 1) { userStateRepository.save(USER_ID, expectedState) }
        }
    }

    @Nested
    inner class ProcessState {

        @Test
        fun `should handle Success result, save new state and return message`() = runTest {
            // Arrange
            val initialState = UserState<TestUserSession>()
            val finalState = initialState.copy(userSession = TestUserSession(2))
            val expectedText = "Success, let's continue"
            val expectedKeyboard: ReplyMarkup = mockk()

            val stepResult = StepResult.Success(finalState, expectedText, expectedKeyboard)

            coEvery { userStateRepository.find(USER_ID) } returns initialState
            coEvery { mockStep.process(USER_ID, initialState, any()) } returns stepResult

            // Act
            val result = manager.processState(USER_ID, "Some user input")

            // Assert
            assertEquals(expectedText, result.text)
            assertEquals(expectedKeyboard, result.keyboard)
            coVerify(exactly = 1) { userStateRepository.save(USER_ID, finalState) }
        }

        @Test
        fun `should handle Fail result with state update and save it`() = runTest {
            // Arrange
            val initialState = UserState<TestUserSession>()
            val errorState = initialState.copy(userSession = TestUserSession(99))
            val expectedError = "Invalid format. Try again."

            val stepResult = StepResult.Fail(errorState, expectedError)

            coEvery { userStateRepository.find(USER_ID) } returns initialState
            coEvery { mockStep.process(USER_ID, initialState, any()) } returns stepResult

            // Act
            val result = manager.processState(USER_ID, "Invalid input")

            // Assert
            assertEquals(expectedError, result.text)
            assertNull(result.keyboard)
            coVerify(exactly = 1) { userStateRepository.save(USER_ID, errorState) }
        }

        @Test
        fun `should handle Fail result without state update and not call save`() = runTest {
            // Arrange
            val initialState = UserState<TestUserSession>()
            val expectedError = "Fatal error. State not changed."
            val stepResult = StepResult.Fail<TestUserSession>(null, expectedError)

            coEvery { userStateRepository.find(USER_ID) } returns initialState
            coEvery { mockStep.process(USER_ID, initialState, any()) } returns stepResult

            // Act
            val result = manager.processState(USER_ID, "Some bad input")

            // Assert
            assertEquals(expectedError, result.text)
            coVerify(exactly = 0) { userStateRepository.save(any(), any()) }
        }

        @Test
        fun `should process states sequentially when called concurrently for same user`() = runTest {
            // Arrange
            val msgA = "Message A"
            val msgB = "Message B"
            val initialState = UserState<TestUserSession>(userSession = TestUserSession(1))
            val stateAfterA = initialState.copy(userSession = TestUserSession(2))
            val stateAfterB = stateAfterA.copy(userSession = TestUserSession(3))

            coEvery { userStateRepository.find(USER_ID) } returns initialState andThen stateAfterA

            coEvery { mockStep.process(USER_ID, initialState, msgA) } returns StepResult.Success(stateAfterA, "Response A")
            coEvery { mockStep.process(USER_ID, stateAfterA, msgB) } returns StepResult.Success(stateAfterB, "Response B")

            // Act
            val deferredA = async { manager.processState(USER_ID, msgA) }
            val deferredB = async { manager.processState(USER_ID, msgB) }
            deferredA.await()
            deferredB.await()

            // Assert
            coVerifySequence {
                userStateRepository.find(USER_ID)
                mockStep.process(USER_ID, initialState, msgA)
                userStateRepository.save(USER_ID, stateAfterA)

                userStateRepository.find(USER_ID)
                mockStep.process(USER_ID, stateAfterA, msgB)
                userStateRepository.save(USER_ID, stateAfterB)
            }
        }
    }
}