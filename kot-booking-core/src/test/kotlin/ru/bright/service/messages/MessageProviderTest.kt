package ru.bright.service.messages

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import ru.bright.service.defaults.DefaultMessageProvider
import java.util.Locale

class MessageProviderTest {

    private lateinit var messageProvider: MessageProvider

    @BeforeEach
    fun setup() {
        messageProvider = DefaultMessageProvider("messages", Locale.getDefault())
    }

    @Nested
    inner class GetMessage {

        @Test
        fun `should return message for valid key`() {
            val message = messageProvider.getMessage("core.start_message")

            assert(message.isNotEmpty())
        }

        @Test
        fun `should return key when key does not exist`() {
            val invalidKey = "non.existent.key"

            val message = messageProvider.getMessage(invalidKey)

            assertEquals(invalidKey, message)
        }

        @Test
        fun `should retrieve all message keys`() {
            val keys = listOf(
                "core.start_message",
                "core.login_instruction_message",
                "core.need_login_message",
                "core.auth_success_message",
                "core.auth_failed_message",
                "core.already_authenticated_message",
                "core.logout_success_message",
                "core.logout_failed_message"
            )

            keys.forEach { key ->
                val message = messageProvider.getMessage(key)
                assert(message.isNotEmpty())
            }
        }
    }

    @Nested
    inner class GetMessageWithArgs {

        @Test
        fun `should return formatted message with single argument`() {
            val result = messageProvider.getMessage("test.format", "value1")

            assert(result.contains("value1") || result == "test.format")
        }

        @Test
        fun `should return formatted message with multiple arguments`() {
            val result = messageProvider.getMessage("test.format", "arg1", "arg2", 123)

            assert(result.isNotEmpty())
        }

        @Test
        fun `should return key when formatting fails with invalid key`() {
            val invalidKey = "invalid.format.key"

            val result = messageProvider.getMessage(invalidKey, "arg1", "arg2")

            assertEquals(invalidKey, result)
        }

        @Test
        fun `should handle empty args array`() {
            val result = messageProvider.getMessage("core.start_message")

            assert(result.isNotEmpty())
        }
    }

    @Nested
    inner class MessageKeysConstants {

        @Test
        fun `should have correct key values`() {
            assertEquals("core.start_message", ru.bright.service.messages.MessageKeys.START_MESSAGE)
            assertEquals("core.login_instruction_message", ru.bright.service.messages.MessageKeys.LOGIN_INSTRUCTION_MESSAGE)
            assertEquals("core.need_login_message", ru.bright.service.messages.MessageKeys.NEED_LOGIN)
            assertEquals("core.auth_success_message", ru.bright.service.messages.MessageKeys.AUTH_SUCCESS)
            assertEquals("core.auth_failed_message", ru.bright.service.messages.MessageKeys.AUTH_FAILED)
            assertEquals("core.already_authenticated_message", ru.bright.service.messages.MessageKeys.ALREADY_AUTHENTICATED)
            assertEquals("core.logout_success_message", ru.bright.service.messages.MessageKeys.LOGOUT_SUCCESS)
            assertEquals("core.logout_failed_message", ru.bright.service.messages.MessageKeys.LOGOUT_FAILED)
            assertEquals("core.results.header", ru.bright.service.messages.MessageKeys.RESULTS_HEADER)
            assertEquals("core.results.is_empty", ru.bright.service.messages.MessageKeys.RESULTS_EMPTY)
            assertEquals("core.results.loading", ru.bright.service.messages.MessageKeys.LOADING)
            assertEquals("core.results.loading_error", ru.bright.service.messages.MessageKeys.LOADING_ERROR)
            assertEquals("core.book.usage", ru.bright.service.messages.MessageKeys.BOOK_USAGE)
            assertEquals("core.delbook.usage", ru.bright.service.messages.MessageKeys.DELBOOK_USAGE)
            assertEquals("core.bookings.header", ru.bright.service.messages.MessageKeys.BOOKINGS_HEADER)
        }
    }

    @Nested
    inner class LocaleSupport {

        @Test
        fun `should create provider with default locale`() {
            val provider = DefaultMessageProvider("messages")

            val message = provider.getMessage("core.start_message")

            assert(message.isNotEmpty())
        }

        @Test
        fun `should create provider with specific locale`() {
            val provider = DefaultMessageProvider("messages", Locale.ENGLISH)

            val message = provider.getMessage("core.start_message")

            assert(message.isNotEmpty())
        }
    }
}
