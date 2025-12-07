package ru.bright.service.provider
import ru.bright.model.TimeSlot
import ru.bright.model.UserSession
import ru.bright.model.UserState
import ru.bright.service.DataProvider
import java.time.Instant
import java.time.ZonedDateTime

class ItmoTimeSlotsProvider(val cacheProvider: CacheProvider) : DataProvider<UserSession, TimeSlot> {

    override suspend fun getItems(
        userState: UserState<UserSession>,
        page: Int,
        pageSize: Int
    ): Result<Pair<Int, List<TimeSlot>>> {
        val allSlots = cacheProvider.getAll().filter {
            Instant.now().isBefore(ZonedDateTime.parse(it.date).toInstant())
        } .sortedBy { it.date }
        val pagedSlots = allSlots
            .drop(page * pageSize)
            .take(pageSize)

        return Result.success(allSlots.size to pagedSlots)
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
        val filteredItems = cacheProvider.getAll().filter {
            Instant.now().isBefore(ZonedDateTime.parse(it.date).toInstant())
        } .filter { timeSlot ->
            val itemString = timeSlot.toString()
            words.all { word ->
                itemString.contains(word, ignoreCase = true)
            }
        }.sortedBy { it.date }
        val pagedSlots = filteredItems
            .drop(page * pageSize)
            .take(pageSize)
        return Result.success(filteredItems.size to pagedSlots)
    }


}