package ru.bright.service

import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.security.RateLimiter
import ru.bright.service.auth.AuthService
import ru.bright.service.defaults.DefaultLoginWaitingStep
import ru.bright.service.dialog.StepResult
import ru.bright.service.messages.MessageProvider

class RateLimitedLoginStep (
    messageProvider: MessageProvider,
    authService: AuthService<UserSession>,
    private val rateLimiter: RateLimiter
) : DefaultLoginWaitingStep<UserSession>(messageProvider, authService) {

    override suspend fun process(
        userChatId: Long,
        userState: UserState<UserSession>,
        clientMessage: String
    ): StepResult<UserSession> {
        if (!rateLimiter.checkLimit(userChatId, maxAttempts = 5, windowMs = 300000)) {
            return buildFailedStepWithMessageAndStateNone(
                userState,
                "Превышен лимит попыток входа. Попробуйте через 5 минут."
            )
        }
        return super.process(userChatId, userState, clientMessage)
    }
}
