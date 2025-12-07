package ru.bright.service.render

import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import org.slf4j.LoggerFactory
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.DataProvider
import ru.bright.service.exceptions.TooManyWordsException
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

abstract class PaginationPresenter<US : BaseUserSession, T>(val messageProvider: MessageProvider,
                                  private val dataProvider: DataProvider<US, T>,
                                  private val itemsPerPage: Int = 2) {


    private val logger = LoggerFactory.getLogger(PaginationPresenter::class.java)
    abstract val callBackPrefix: String
    abstract val headerBuilder: (resultsCount: Int) -> String

    suspend fun renderPage(userState: UserState<US>, page: Int, vararg words: String): Pair<String, InlineKeyboardMarkup> {

        val result = if(words.isEmpty()) {
            dataProvider.getItems(userState, page, itemsPerPage)
        } else {
            dataProvider.getItemsWithMatches(userState, page, itemsPerPage, *words)
        }

        val (totalCount, items) = result.fold(
            onSuccess = {
                it
            },
            onFailure = {
                return messageProvider.getMessage(MessageKeys.DATA_LOADING_ERROR) to InlineKeyboardMarkup.create()
            }
        )

        val totalPages = if (totalCount > 0) ((totalCount - 1) / itemsPerPage) + 1 else 1
        val safePage = page.coerceIn(0, (totalPages - 1)).coerceAtLeast(0)

        val text = buildText(items, userState, safePage, totalCount)
        if (text.length > 4096) {
            logger.error("Text too long: ${text.length} > 4096")
            return messageProvider.getMessage(MessageKeys.TOO_MUCH_DATA_ON_PAGE) to InlineKeyboardMarkup.create()
        }

        val keyboard = createKeyboard(safePage, totalPages, *words)

        return text to keyboard.getOrElse {
            if(it is TooManyWordsException) {
                return messageProvider.getMessage(MessageKeys.TOO_MANY_KEYWORDS) to InlineKeyboardMarkup.create()
            }
            logger.warn("Unknown error " + it.message)
            return messageProvider.getMessage(MessageKeys.UNKNOWN_ERROR) to InlineKeyboardMarkup.create()
        }
    }

    private suspend fun buildText(items: List<T>, userState: UserState<US>, page: Int, totalCount: Int): String {
        return buildString {
            if (page == 0) {
                appendLine(headerBuilder(totalCount))
                appendLine()
            }
            if (totalCount == 0) {
                appendLine(messageProvider.getMessage(MessageKeys.RESULTS_EMPTY))
                return@buildString
            }
            items.forEach { res ->
                append(dataProvider.mapItemToString(res))
                appendLine()
                appendLine()
            }
        }
    }

    private fun createKeyboard(page: Int, totalPages: Int, vararg words: String): Result<InlineKeyboardMarkup> {

        val wordsSeparator = "#"
        val dataSeparator = ":"

        val wordsString = words.joinToString(separator = wordsSeparator)

        val wordsData = if (wordsString.isNotEmpty()) "$dataSeparator$wordsString" else ""

        val maxDataLength = 64
        val testDataLength = "$callBackPrefix$dataSeparator${page - 1}$wordsData".toByteArray().size

        if (testDataLength > maxDataLength) {
            return Result.failure(TooManyWordsException(messageProvider.getMessage(MessageKeys.TOO_MANY_KEYWORDS)))
        }

        val buttons = mutableListOf<InlineKeyboardButton>()
        val prevPage = page - 1
        val nextPage = page + 1

        if (page > 0) {
            buttons.add(InlineKeyboardButton.CallbackData("⬅️", "$callBackPrefix${dataSeparator}0$wordsData"))
            buttons.add(InlineKeyboardButton.CallbackData("$page", "$callBackPrefix${dataSeparator}$prevPage$wordsData"))
        }

        buttons.add(InlineKeyboardButton.CallbackData("·${page + 1}·", "$callBackPrefix:ignore"))

        if (page < totalPages - 1) {
            buttons.add(InlineKeyboardButton.CallbackData("${page + 2}", "$callBackPrefix${dataSeparator}$nextPage$wordsData"))
            buttons.add(InlineKeyboardButton.CallbackData("➡️", "$callBackPrefix${dataSeparator}${totalPages - 1}$wordsData"))
        }

        return Result.success(InlineKeyboardMarkup.create(listOf(buttons)))
    }
}