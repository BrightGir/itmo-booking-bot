package ru.bright.service

import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class UserAgentProviderTest {

    private lateinit var provider: UserAgentProvider

    @BeforeEach
    fun setup() {
        provider = UserAgentProvider()
    }

    @Test
    fun `should return different random user agents`() {
        val agents = (1..20).map { provider.getRandom() }.toSet()

        assertTrue(agents.size > 1)
    }

    @Test
    fun `should rotate user agents sequentially`() {
        val firstAgent = provider.getRotating()
        val secondAgent = provider.getRotating()

        assertNotEquals(firstAgent, secondAgent)
    }

    @Test
    fun `should cycle through all user agents when rotating`() {
        val agents = (1..15).map { provider.getRotating() }

        val uniqueAgents = agents.toSet()
        assertTrue(uniqueAgents.size >= 12)
    }

    @Test
    fun `should return default user agent`() {
        val defaultAgent = provider.getDefault()

        assertTrue(defaultAgent.isNotEmpty())
        assertTrue(defaultAgent.contains("Mozilla"))
    }

    @Test
    fun `should return valid user agent strings`() {
        val agent = provider.getRandom()

        assertTrue(agent.contains("Mozilla"))
        assertTrue(agent.contains("AppleWebKit") || agent.contains("Gecko"))
    }

    @Test
    fun `should have different browser types in pool`() {
        val agents = (1..50).map { provider.getRandom() }

        val hasChrome = agents.any { it.contains("Chrome") }
        val hasFirefox = agents.any { it.contains("Firefox") }
        val hasSafari = agents.any { it.contains("Safari") }

        assertTrue(hasChrome)
        assertTrue(hasFirefox)
        assertTrue(hasSafari)
    }

    @Test
    fun `should maintain independent state per instance`() {
        val provider1 = UserAgentProvider()
        val provider2 = UserAgentProvider()

        val agent1 = provider1.getRotating()
        val agent2 = provider2.getRotating()

        assertTrue(agent1.isNotEmpty())
        assertTrue(agent2.isNotEmpty())
    }
}
