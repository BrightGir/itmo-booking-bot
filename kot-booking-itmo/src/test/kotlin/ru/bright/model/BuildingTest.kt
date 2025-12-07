package ru.bright.model

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class BuildingTest {

    @Test
    fun `should have correct IDs for all buildings`() {
        assertEquals(273L, Building.LOMO.id)
        assertEquals(5L, Building.KRONVA.id)
        assertEquals(335L, Building.OTHER.id)
    }

    @Test
    fun `should have correct descriptions`() {
        assertEquals("Ломоносова 9", Building.LOMO.description)
        assertEquals("Кронверский 49", Building.KRONVA.description)
        assertEquals("Другое здание", Building.OTHER.description)
    }

    @Test
    fun `should find building by ID`() {
        val lomoBuilding = Building.entries.firstOrNull { it.id == 273L }
        val kronvaBuilding = Building.entries.firstOrNull { it.id == 5L }

        assertEquals(Building.LOMO, lomoBuilding)
        assertEquals(Building.KRONVA, kronvaBuilding)
    }

    @Test
    fun `should contain all expected buildings`() {
        val buildings = Building.entries

        assertEquals(3, buildings.size)
        assertTrue(buildings.contains(Building.LOMO))
        assertTrue(buildings.contains(Building.KRONVA))
        assertTrue(buildings.contains(Building.OTHER))

    }
}
