package ru.bright

import com.github.kotlintelegrambot.Bot
import com.github.kotlintelegrambot.bot
import com.github.kotlintelegrambot.dispatch
import com.github.kotlintelegrambot.dispatcher.callbackQuery
import com.github.kotlintelegrambot.dispatcher.command
import com.github.kotlintelegrambot.dispatcher.handlers.CommandHandlerEnvironment
import com.github.kotlintelegrambot.dispatcher.text
import com.github.kotlintelegrambot.entities.BotCommand
import com.github.kotlintelegrambot.entities.ChatId
import com.github.kotlintelegrambot.entities.ParseMode
import ru.bright.model.BaseUserSession
import ru.bright.model.StateType
import ru.bright.service.ConversationStateManager
import ru.bright.service.auth.UserStateRepository
import ru.bright.service.callback.CallbackHandler
import ru.bright.service.dialog.StepFactory
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider
import ru.bright.service.security.GlobalRateLimiter

class BookingBot<US : BaseUserSession>(stepFactory: StepFactory<US>,
                                       userStateRepository: UserStateRepository<US>,
                                       private val callbackHandlers: List<CallbackHandler<US>>,
                                       private val botToken: String,
                                       private val messageProvider: MessageProvider,
                                       private val globalRateLimiter: GlobalRateLimiter = GlobalRateLimiter()) {

    private val conversationStateManager: ConversationStateManager<US> = ConversationStateManager(stepFactory, userStateRepository)
    
    private companion object {
        const val MAX_MESSAGE_LENGTH = 1000
    }

    val telegramBot: Bot = bot {
        token = botToken

        dispatch {
            callbackQuery {
                val chatId = callbackQuery.message?.chat?.id ?: return@callbackQuery
                
                if (!globalRateLimiter.checkCallback(chatId)) {
                    bot.answerCallbackQuery(callbackQuery.id, text = messageProvider.getMessage(MessageKeys.RATE_LIMIT_MESSAGE))
                    return@callbackQuery
                }
                
                val data = callbackQuery.data
                
                val handler = callbackHandlers.find { it.canHandle(data) }
                handler?.handle(conversationStateManager.getState(chatId), bot, callbackQuery)
            }
            val handleCommand: suspend (CommandHandlerEnvironment, StateType) -> Unit = handleCommand@{ ce, type ->
                val chatId = ce.message.chat.id
                
                if (!globalRateLimiter.checkCommand(chatId)) {
                    ce.bot.sendMessage(
                        chatId = ChatId.fromId(chatId),
                        text = messageProvider.getMessage(MessageKeys.RATE_LIMIT_MESSAGE)
                    )
                    return@handleCommand
                }

                conversationStateManager.setStateType(chatId, type)
                val msgText = ce.message.text ?: return@handleCommand
                
                if (msgText.length > MAX_MESSAGE_LENGTH) {
                    ce.bot.sendMessage(
                        chatId = ChatId.fromId(chatId),
                        text = messageProvider.getMessage(MessageKeys.MESSAGE_TOO_LONG, MAX_MESSAGE_LENGTH)
                    )
                    return@handleCommand
                }
                
                val result = conversationStateManager.processState(chatId, msgText)
                if (result.text == null) return@handleCommand
                ce.bot.sendMessage(
                    parseMode = ParseMode.MARKDOWN,
                    chatId = ChatId.fromId(chatId),
                    text = result.text,
                    replyMarkup = result.keyboard
                )
            }
            command("start") {
                handleCommand(this, StateType.StartCommand)
            }
            command("login") {
                handleCommand(this, StateType.LoginCommand)
            }
            command("show") {
                handleCommand(this, StateType.ShowCommand)
            }
            command("bookings") {
                handleCommand(this, StateType.BookingsCommand)
            }
            command("book") {
              handleCommand(this, StateType.BookCommand)
            }
            command("delbook") {
                handleCommand(this, StateType.DelBookCommand)
            }
            command("logout") {
                handleCommand(this, StateType.LogoutCommand)
            }
            command("user") {
                handleCommand(this, StateType.UserCommand)
            }
            text {
                val chatId = this.message.chat.id
                val text = this.message.text
                if (text?.startsWith("/") == true) return@text
                
                if (!globalRateLimiter.checkCommand(chatId)) {
                    bot.sendMessage(
                        chatId = ChatId.fromId(chatId),
                        text = messageProvider.getMessage(MessageKeys.RATE_LIMIT_MESSAGE)
                    )
                    return@text
                }
                
                if (text != null && text.length > MAX_MESSAGE_LENGTH) {
                    bot.sendMessage(
                        chatId = ChatId.fromId(chatId),
                        text = messageProvider.getMessage(MessageKeys.MESSAGE_TOO_LONG, MAX_MESSAGE_LENGTH)
                    )
                    return@text
                }
                
                this.message.text?.let { text ->
                    conversationStateManager.processState(chatId, text).let {
                        it.text?.let { text ->
                            bot.sendMessage(
                                ChatId.fromId(chatId),
                                parseMode = ParseMode.MARKDOWN,
                                text = it.text,
                                replyMarkup = it.keyboard
                            )
                        }
                    }
                }
            }
        }
    }

    fun run() {
        telegramBot.setMyCommands(
            listOf(
                BotCommand("start", "Start bot"),
                BotCommand("login", "Login to system"),
                BotCommand("logout", "Logout from the system"),
                BotCommand("show", "Show available bookings"),
                BotCommand("bookings", "Show your bookings"),
                BotCommand("book", "Book item"),
                BotCommand("delbook", "Delete booking"),
                BotCommand("user", "Show user info")
            )
        )
        println("Bot is started")
        telegramBot.startPolling()
    }

}