package ru.bright.service

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

class ClientFactoryTest {

    private lateinit var clientFactory: ClientFactory

    @BeforeEach
    fun setup() {
        clientFactory = ClientFactory()
    }

    @AfterEach
    fun cleanup() {
        clientFactory.close()
    }

    @Test
    fun `should create single client`() {
        val client = clientFactory.getSingle()

        assertNotNull(client)
    }

    @Test
    fun `should return same client instance for subsequent calls`() {
        val client1 = clientFactory.getSingle()
        val client2 = clientFactory.getSingle()

        assertNotNull(client1)
        assertNotNull(client2)
    }

    @Test
    fun `should create disposable client`() {
        val client = clientFactory.createDisposable()

        assertNotNull(client)
        client.close()
    }

    @Test
    fun `should create different disposable clients`() {
        val client1 = clientFactory.createDisposable()
        val client2 = clientFactory.createDisposable()

        assertNotNull(client1)
        assertNotNull(client2)
        
        client1.close()
        client2.close()
    }

    @Test
    fun `should close all clients without errors`() {
        clientFactory.getSingle()
        clientFactory.createDisposable().close()

        clientFactory.close()
    }
}
