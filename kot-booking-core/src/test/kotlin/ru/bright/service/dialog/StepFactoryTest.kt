package ru.bright.service.dialog

import io.mockk.mockk
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.TestUserSession
import ru.bright.model.StateType
import ru.bright.model.UserState
import ru.bright.service.auth.AuthService
import ru.bright.service.messages.MessageProvider

class TestStepFactory(
    messageProvider: MessageProvider,
    authService: AuthService<TestUserSession>
) : StepFactory<TestUserSession>(messageProvider, authService) {

    val noneStep = TestAbstractStep(messageProvider, "none")
    val loginCommandStep = TestAbstractStep(messageProvider, "loginCommand")
    val startCommandStep = TestAbstractStep(messageProvider, "startCommand")
    val logoutCommandStep = TestAbstractStep(messageProvider, "logoutCommand")
    val waitingLoginStep = TestAbstractStep(messageProvider, "waitingLogin")
    val showCommandStep = TestAbstractStep(messageProvider, "showCommand")
    val bookCommandStep = TestAbstractStep(messageProvider, "bookCommand")
    val delBookCommandStep = TestAbstractStep(messageProvider, "delBookCommand")
    val bookingsCommandStep = TestAbstractStep(messageProvider, "bookingsCommand")
    val userCommandStep = TestAbstractStep(messageProvider, "userCommand")

    override fun getNoneStateHandler() = noneStep
    override fun getLoginCommandStateHandler() = loginCommandStep
    override fun getStartCommandStateHandler() = startCommandStep
    override fun getLogoutCommandStateHandler() = logoutCommandStep
    override fun getLoginWaitingStateHandler() = waitingLoginStep
    override fun getShowCommandStateHandler() = showCommandStep
    override fun getBookCommandStateHandler() = bookCommandStep
    override fun getDelBookCommandStateHandler() = delBookCommandStep
    override fun getBookingsCommandStateHandler() = bookingsCommandStep
    override fun getUserCommandStateHandler() = userCommandStep
}

class TestAbstractStep(
    messageProvider: MessageProvider,
    val identifier: String
) : AbstractStep<TestUserSession>(messageProvider) {
    override suspend fun process(userChatId: Long, userState: UserState<TestUserSession>, clientMessage: String): StepResult<TestUserSession> {
        return StepResult.Success(userState, identifier)
    }
}

class StepFactoryTest {

    private val messageProvider: MessageProvider = mockk()
    private val authService: AuthService<TestUserSession> = mockk()
    private lateinit var factory: TestStepFactory

    @BeforeEach
    fun setup() {
        factory = TestStepFactory(messageProvider, authService)
    }

    @Nested
    inner class GetStepForState {

        @Test
        fun `should return None step for None state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.None)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.noneStep)
        }

        @Test
        fun `should return LoginCommand step for LoginCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.LoginCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.loginCommandStep)
        }

        @Test
        fun `should return StartCommand step for StartCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.StartCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.startCommandStep)
        }

        @Test
        fun `should return LogoutCommand step for LogoutCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.LogoutCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.logoutCommandStep)
        }

        @Test
        fun `should return WaitingLogin step for WaitingLogin state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.WaitingLogin)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.waitingLoginStep)
        }

        @Test
        fun `should return ShowCommand step for ShowCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.ShowCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.showCommandStep)
        }

        @Test
        fun `should return BookCommand step for BookCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.BookCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.bookCommandStep)
        }

        @Test
        fun `should return DelBookCommand step for DelBookCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.DelBookCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.delBookCommandStep)
        }

        @Test
        fun `should return BookingsCommand step for BookingsCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.BookingsCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.bookingsCommandStep)
        }

        @Test
        fun `should return UserCommand step for UserCommand state`() {
            val userState = UserState<TestUserSession>(stateType = StateType.UserCommand)

            val step = factory.getStepForState(userState)

            assertTrue(step === factory.userCommandStep)
        }
    }

    @Nested
    inner class AllStates {

        @Test
        fun `should handle all possible state types`() {
            val stateTypes = listOf(
                StateType.None,
                StateType.LoginCommand,
                StateType.StartCommand,
                StateType.LogoutCommand,
                StateType.WaitingLogin,
                StateType.ShowCommand,
                StateType.BookCommand,
                StateType.DelBookCommand,
                StateType.BookingsCommand,
                StateType.UserCommand
            )

            stateTypes.forEach { stateType ->
                val userState = UserState<TestUserSession>(stateType = stateType)
                val step = factory.getStepForState(userState)
                assertTrue(step is AbstractStep)
            }
        }
    }
}
