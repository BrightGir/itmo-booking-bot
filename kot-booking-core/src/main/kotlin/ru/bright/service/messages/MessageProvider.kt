package ru.bright.service.messages

interface MessageProvider {
    fun getMessage(key: String): String
    fun getMessage(key: String, vararg args: Any): String
}

object MessageKeys {
    const val START_MESSAGE = "core.start_message"
    const val LOGIN_INSTRUCTION_MESSAGE = "core.login_instruction_message"
    const val NEED_LOGIN = "core.need_login_message"
    const val AUTH_SUCCESS = "core.auth_success_message"
    const val AUTH_FAILED = "core.auth_failed_message"
    const val ALREADY_AUTHENTICATED = "core.already_authenticated_message"
    const val LOGOUT_SUCCESS = "core.logout_success_message"
    const val LOGOUT_FAILED = "core.logout_failed_message"
    const val RESULTS_HEADER = "core.results.header"
    const val RESULTS_EMPTY = "core.results.is_empty"
    const val LOADING = "core.results.loading"
    const val LOADING_ERROR = "core.results.loading_error"
    const val BOOK_USAGE = "core.book.usage"
    const val DELBOOK_USAGE = "core.delbook.usage"
    const val BOOKINGS_HEADER = "core.bookings.header"
    const val RATE_LIMIT_MESSAGE = "core.rate_limit_message"
    const val MESSAGE_TOO_LONG = "core.message_too_long"
    const val DATA_LOADING_ERROR = "core.data_loading_error"
    const val TOO_MUCH_DATA_ON_PAGE = "core.too_much_data_on_page"
    const val TOO_MANY_KEYWORDS = "core.too_many_keywords"
    const val UNKNOWN_ERROR = "core.unknown_error"
}
