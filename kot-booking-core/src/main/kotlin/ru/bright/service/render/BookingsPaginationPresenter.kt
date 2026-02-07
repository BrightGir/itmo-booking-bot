package ru.bright.service.render

import ru.bright.model.BaseUserSession
import ru.bright.service.DataProvider
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class BookingsPaginationPresenter<US : BaseUserSession, T>(messageProvider: MessageProvider, dataProvider: DataProvider<US, T>,
                                    override val callBackPrefix: String = "bookings",
                                    override val headerBuilder: (resultsCount: Int) -> String
                                    = {messageProvider.getMessage(MessageKeys.BOOKINGS_HEADER, it)}

) : PaginationPresenter<US, T>(messageProvider, dataProvider, itemsPerPage = 10) {



}

