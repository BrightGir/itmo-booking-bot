package ru.bright.service.render

import ru.bright.model.BaseUserSession
import ru.bright.service.DataProvider
import ru.bright.service.messages.MessageKeys
import ru.bright.service.messages.MessageProvider

class ResultsPaginationPresenter<US : BaseUserSession, T>(messageProvider: MessageProvider, dataProvider: DataProvider<US, T>,
                                    override val callBackPrefix: String = "results",
                                    override val headerBuilder: (resultsCount: Int) -> String
                                    = {messageProvider.getMessage(MessageKeys.RESULTS_HEADER, it)}

) : PaginationPresenter<US, T>(messageProvider, dataProvider, itemsPerPage = 15) {



}

