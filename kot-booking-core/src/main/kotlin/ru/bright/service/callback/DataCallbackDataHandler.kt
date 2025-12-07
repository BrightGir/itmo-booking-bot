package ru.bright.service.callback

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.entities.CallbackQuery
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.ParseMode
import com.github.kotlintelegrambot.entities.ReplyMarkup
import org.slf4j.LoggerFactory
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.messages.MessageKeys
import ru.bright.service.render.PaginationPresenter

class DataCallbackDataHandler<US: BaseUserSession>(private val presenter: PaginationPresenter<US, *>)
    : CallbackHandler<US> {

    private val logger = LoggerFactory.getLogger(DataCallbackDataHandler::class.java)
    override val prefix: String = presenter.callBackPrefix

    override suspend fun handle(userState: UserState<US>, bot: Bot, callbackQuery: CallbackQuery) {
        val data = callbackQuery.data
        val message = callbackQuery.message ?: return

        if (data.endsWith("ignore")) {
            bot.answerCallbackQuery(callbackQuery.id)
            return
        }

        // Формат: ПРЕФИКС:СТРАНИЦА:СЛОВО1#СЛОВО2#...

        val parts = data.split(":")
        val page = parts.getOrNull(1)?.toIntOrNull() ?: return
        val words: Array<String> = parts.getOrNull(2)
            ?.takeIf { it.isNotBlank() }
            ?.split("#")
            ?.filter { it.isNotBlank() }
            ?.toTypedArray()
            ?: emptyArray()

        val edit: (text: String, keyboard: ReplyMarkup?) -> Unit = { t, k ->
            bot.editMessageText(
                chatId = ChatId.fromId(message.chat.id),
                messageId = message.messageId,
                text = t,
                replyMarkup = k,
                parseMode = ParseMode.MARKDOWN,
                disableWebPagePreview = true
            )
        }

        bot.answerCallbackQuery(callbackQuery.id)
        edit(presenter.messageProvider.getMessage(MessageKeys.LOADING), null)
        val (text, keyboard) = presenter.renderPage(userState, page, *words)

        try {
            edit(text, keyboard)
        } catch (e: Exception) {
            logger.warn("Error while page render: ${e.message}")
            edit(presenter.messageProvider.getMessage(MessageKeys.LOADING_ERROR), null)
        }
    }

}