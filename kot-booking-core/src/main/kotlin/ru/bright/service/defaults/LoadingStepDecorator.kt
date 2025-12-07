package ru.bright.service.defaults

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.ChatId
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.dialog.AbstractStep
import ru.bright.service.dialog.StepResult

class LoadingStepDecorator<US : BaseUserSession>(
    private val bot: Bot,
    private val innerStep: AbstractStep<US>,
    private val loadingText: String = "Loading..."
) : AbstractStep<US>(innerStep.messageProvider) {

    override suspend fun process(userChatId: Long, userState: UserState<US>, clientMessage: String): StepResult<US> {
        var loadingMessageId: Long? = null

        try {
            val response = bot.sendMessage(
                chatId = ChatId.fromId(userChatId),
                text = loadingText
            )
            loadingMessageId = response.get().messageId
        } catch (e: Exception) {
            e.printStackTrace()
        }

        try {
            return innerStep.process(userChatId, userState, clientMessage)
        } finally {
            if (loadingMessageId != null) {
                try {
                    bot.deleteMessage(ChatId.fromId(userChatId), loadingMessageId)
                } catch (_: Exception) {

                }
            }
        }
    }
}