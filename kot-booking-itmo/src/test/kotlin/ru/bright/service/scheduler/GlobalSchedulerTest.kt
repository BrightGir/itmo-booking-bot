package ru.bright.service.scheduler

import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.MockRequestHandleScope
import io.ktor.client.engine.mock.respond
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.HttpResponseData
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import io.ktor.serialization.kotlinx.json.json
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import ru.bright.model.Building
import ru.bright.model.DaySchedule
import ru.bright.model.ScheduleResponse
import ru.bright.model.TimeSlot
import ru.bright.service.ClientFactory
import ru.bright.service.provider.CacheProvider
import ru.bright.service.provider.ServiceTokenProvider
import java.io.IOException

class GlobalSchedulerTest {
    private val savedSlot = slot(1)
    private val newSlot = slot(2)
    private val cache = CacheProvider().apply { update(listOf(savedSlot)) }
    private val clientFactory = mockk<ClientFactory>()
    private val tokenProvider = mockk<ServiceTokenProvider>()
    private val scheduler = GlobalScheduler(cache, clientFactory, tokenProvider, mockk(), mockk())

    @Test
    fun `keeps cached schedule when ITMO returns an API error`() = runTest {
        val refreshed = refresh {
            scheduleResponse(ScheduleResponse(errorCode = 401, errorMessage = "Unauthorized"))
        }

        assertFalse(refreshed)
        assertEquals(listOf(savedSlot), cache.getAll())
    }

    @Test
    fun `keeps cached schedule when every request throws`() = runTest {
        val refreshed = refresh { throw IOException("Connection interrupted") }

        assertFalse(refreshed)
        assertEquals(listOf(savedSlot), cache.getAll())
    }

    @Test
    fun `keeps cached schedule when only some buildings load`() = runTest {
        val refreshed = refresh { building ->
            val response = if (building == Building.LOMO.id) scheduleWith(newSlot) else ScheduleResponse(401)
            scheduleResponse(response)
        }

        assertFalse(refreshed)
        assertEquals(listOf(savedSlot), cache.getAll())
    }

    @Test
    fun `keeps cached schedule when a successful response has no result`() = runTest {
        val refreshed = refresh { building ->
            val response = if (building == Building.LOMO.id) scheduleWith(newSlot) else ScheduleResponse(0)
            scheduleResponse(response)
        }

        assertFalse(refreshed)
        assertEquals(listOf(savedSlot), cache.getAll())
    }

    @Test
    fun `keeps cached schedule when HTTP fails despite a success payload`() = runTest {
        val refreshed = refresh {
            scheduleResponse(scheduleWith(newSlot), HttpStatusCode.BadGateway)
        }

        assertFalse(refreshed)
        assertEquals(listOf(savedSlot), cache.getAll())
    }

    @Test
    fun `replaces cached schedule when all buildings load`() = runTest {
        val refreshed = refresh { building ->
            val response = if (building == Building.LOMO.id) scheduleWith(newSlot) else ScheduleResponse(0, result = emptyList())
            scheduleResponse(response)
        }

        assertTrue(refreshed)
        assertEquals(listOf(newSlot), cache.getAll())
    }

    @Test
    fun `clears cached schedule when every building is genuinely empty`() = runTest {
        val refreshed = refresh { scheduleResponse(ScheduleResponse(0, result = emptyList())) }

        assertTrue(refreshed)
        assertTrue(cache.getAll().isEmpty())
    }

    private suspend fun refresh(response: suspend MockRequestHandleScope.(Long) -> HttpResponseData): Boolean {
        val engine = MockEngine { request ->
            val building = requireNotNull(request.url.parameters["building_id"]).toLong()
            response(building)
        }
        return HttpClient(engine) {
            install(ContentNegotiation) { json() }
        }.use { client ->
            every { clientFactory.getSingle() } returns client
            coEvery { tokenProvider.getValidToken() } returns "test-token"
            scheduler.updateGlobalSchedule()
        }
    }

    private fun MockRequestHandleScope.scheduleResponse(
        response: ScheduleResponse,
        status: HttpStatusCode = HttpStatusCode.OK
    ): HttpResponseData = respond(
        Json.encodeToString(response),
        status,
        headersOf(HttpHeaders.ContentType, "application/json")
    )

    private fun scheduleWith(slot: TimeSlot): ScheduleResponse =
        ScheduleResponse(0, result = listOf(DaySchedule("2026-12-11", listOf(slot))))

    private fun slot(id: Long) = TimeSlot(
        id = id,
        timeStart = "08:10",
        timeEnd = "09:40",
        sectionName = "Volleyball",
        roomName = null,
        teacherName = null,
        lessonTypeId = null,
        availableSlots = 5,
        maxSlots = 10,
        date = "2026-12-11T08:10:00+03:00"
    )
}
