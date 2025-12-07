package ru.bright.service.render

import com.github.kotlintelegrambot.entities.InlineKeyboardMarkup
import com.github.kotlintelegrambot.entities.keyboard.InlineKeyboardButton
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.model.BaseUserSession
import ru.bright.model.UserState
import ru.bright.service.DataProvider
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider
import java.io.IOException

data class TestItem(val id: Int, val name: String)
data class TestUserSession(val userId: Long) : BaseUserSession() {
    override val isAuthenticated: Boolean = true
    override val displayInfo: String = "Test User $userId"
}

class TestPaginationPresenter(
    messageProvider: MessageProvider,
    dataProvider: DataProvider<TestUserSession, TestItem>,
    itemsPerPage: Int
) : PaginationPresenter<TestUserSession, TestItem>(messageProvider, dataProvider, itemsPerPage) {
    override val callBackPrefix: String = "test_prefix"
    override val headerBuilder: (resultsCount: Int) -> String = { "Найдено результатов: $it" }
}

class PaginationPresenterTest {

    private val messageProvider: MessageProvider = mockk()
    private val dataProvider: DataProvider<TestUserSession, TestItem> = mockk()
    private lateinit var presenter: TestPaginationPresenter

    private val testUserState = UserState(userSession = TestUserSession(1L))
    private val items = (1..5).map { TestItem(it, "Item $it") }

    @BeforeEach
    fun setup() {
        presenter = TestPaginationPresenter(messageProvider, dataProvider, itemsPerPage = 2)

        coEvery { messageProvider.getMessage(MessageKeys.RESULTS_EMPTY) } returns "Ничего не найдено."
        coEvery { messageProvider.getMessage(MessageKeys.DATA_LOADING_ERROR) } returns "❌ Ошибка загрузки данных. Попробуйте позже."
        coEvery { messageProvider.getMessage(MessageKeys.TOO_MANY_KEYWORDS) } returns "❌ Слишком много ключевых слов"
        coEvery { dataProvider.mapItemToString(any()) } answers { "Элемент: ${firstArg<TestItem>().name}" }
    }

    private fun getCallbackDataFromButton(button: InlineKeyboardButton): String {
        return (button as InlineKeyboardButton.CallbackData).callbackData
    }

    @Nested
    inner class RenderPageHappyPath {

        @Test
        fun `should render first page of multiple pages`() = runTest {
            coEvery { dataProvider.getItems(testUserState, 0, 2) } returns Result.success(5 to items.subList(0, 2))

            val (text, keyboard) = presenter.renderPage(testUserState, 0)

            assertTrue(text.startsWith("Найдено результатов: 5"))
            val buttons = keyboard.inlineKeyboard.first()

            assertEquals("·1·", buttons[0].text)
            assertEquals("test_prefix:ignore", getCallbackDataFromButton(buttons[0]))

            assertEquals("2", buttons[1].text)
            assertEquals("test_prefix:1", getCallbackDataFromButton(buttons[1]))

            assertEquals("➡️", buttons[2].text)
            assertEquals("test_prefix:2", getCallbackDataFromButton(buttons[2]))
        }

        @Test
        fun `should render a middle page`() = runTest {
            coEvery { dataProvider.getItems(testUserState, 1, 2) } returns Result.success(5 to items.subList(2, 4))

            val (_, keyboard) = presenter.renderPage(testUserState, 1)

            val buttons = keyboard.inlineKeyboard.first()

            assertEquals("test_prefix:0", getCallbackDataFromButton(buttons[0])) // ⬅️
            assertEquals("test_prefix:0", getCallbackDataFromButton(buttons[1])) // 1
            assertEquals("test_prefix:2", getCallbackDataFromButton(buttons[3])) // 3
            assertEquals("test_prefix:2", getCallbackDataFromButton(buttons[4])) // ➡️
        }

        @Test
        fun `should render last page`() = runTest {
            coEvery { dataProvider.getItems(testUserState, 2, 2) } returns Result.success(5 to items.subList(4, 5))

            val (_, keyboard) = presenter.renderPage(testUserState, 2)

            val buttons = keyboard.inlineKeyboard.first()

            assertEquals("test_prefix:0", getCallbackDataFromButton(buttons[0])) // ⬅️
            assertEquals("test_prefix:1", getCallbackDataFromButton(buttons[1])) // 2
        }

        @Test
        fun `should call getItemsWithMatches and create correct callbackData when search words are provided`() = runTest {
            val searchWords = arrayOf("search", "term")
            coEvery { dataProvider.getItemsWithMatches(testUserState, 1, 2, *searchWords) } returns Result.success(5 to listOf(items[2]))

            val (_, keyboard) = presenter.renderPage(testUserState, 1, *searchWords)

            coVerify { dataProvider.getItemsWithMatches(testUserState, 1, 2, *searchWords) }
            val buttons = keyboard.inlineKeyboard.first()
            val expectedWordsSuffix = ":search#term"

            assertEquals("test_prefix:0$expectedWordsSuffix", getCallbackDataFromButton(buttons[1]))
            assertEquals("test_prefix:2$expectedWordsSuffix", getCallbackDataFromButton(buttons[3]))
        }
    }

    @Nested
    inner class ErrorHandlingAndEdgeCases {

        @Test
        fun `should handle dataProvider failure`() = runTest {
            coEvery { dataProvider.getItems(any(), any(), any()) } returns Result.failure(IOException("DB is down"))
            val (text, keyboard) = presenter.renderPage(testUserState, 0)
            assertEquals(messageProvider.getMessage(MessageKeys.DATA_LOADING_ERROR), text)
            assertTrue(keyboard.inlineKeyboard.isEmpty())
        }

        @Test
        fun `should handle too many words causing long callback data`() = runTest {
            val longWord = "a".repeat(60)
            coEvery { dataProvider.getItemsWithMatches(any(), any(), any(), any()) } returns Result.success(1 to listOf(items[0]))
            val (text, keyboard) = presenter.renderPage(testUserState, 0, longWord)
            assertEquals(messageProvider.getMessage(MessageKeys.TOO_MANY_KEYWORDS), text)
            assertTrue(keyboard.inlineKeyboard.isEmpty())
        }

        @Test
        fun `should coerce page number if it is out of bounds`() = runTest {
            coEvery { dataProvider.getItems(testUserState, 10, 2) } returns Result.success(5 to items.subList(4, 5))

            // Act
            presenter.renderPage(testUserState, 10)

            // Assert
            coVerify { dataProvider.getItems(testUserState, 10, 2) }
        }
    }
}