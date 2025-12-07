package ru.bright.service

import ru.bright.model.BaseUserSession
import ru.bright.model.UserState

interface DataProvider<US : BaseUserSession, T> {

    suspend fun getItems(userState: UserState<US>, page: Int, pageSize: Int): Result<Pair<Int, List<T>>>

    suspend fun getItemsWithMatches(userState: UserState<US>, page: Int, pageSize: Int, vararg words: String): Result<Pair<Int, List<T>>>

    fun mapItemToString(item: T): String

    fun getItemId(item: T): String
}