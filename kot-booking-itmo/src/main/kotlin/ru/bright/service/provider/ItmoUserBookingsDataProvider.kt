package ru.bright.service.provider

import BookingEntity
import org.jetbrains.exposed.sql.SortOrder
import org.jetbrains.exposed.sql.SqlExpressionBuilder.eq
import org.jetbrains.exposed.sql.select
import org.jetbrains.exposed.sql.selectAll
import org.jetbrains.exposed.sql.transactions.experimental.newSuspendedTransaction
import ru.bright.model.TimeSlot
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.service.DataProvider

class ItmoUserBookingsDataProvider(val cacheProvider: CacheProvider) : DataProvider<UserSession, TimeSlot> {

    override suspend fun getItems(userState: UserState<UserSession>,
                                  page: Int,
                                  pageSize: Int): Result<Pair<Int, List<TimeSlot>>> {
        val session = userState.userSession ?: throw IllegalStateException("Пользователь не найден")
        if(!session.isAuthenticated) throw SecurityException("Требуется авторизация")
        val timeSlotIds: List<Long> = newSuspendedTransaction {
            BookingEntity
                .select { BookingEntity.userId eq session.userChatId }
                .map { it[BookingEntity.timeSlotId] }
        }
        val list: List<TimeSlot> = cacheProvider.getAll().filter { timeSlotIds.contains(it.id) }
        return Result.success(list.size to list)
    }

    override fun getItemId(item: TimeSlot): String {
        return item.id.toString()
    }

    override fun mapItemToString(item: TimeSlot): String {
        return item.toString()
    }

    override suspend fun getItemsWithMatches(
        userState: UserState<UserSession>,
        page: Int,
        pageSize: Int,
        vararg words: String
    ): Result<Pair<Int, List<TimeSlot>>> {
        return Result.success(0 to listOf())
    }

}