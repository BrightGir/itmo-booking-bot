package ru.bright.service

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.plugins.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.plugins.cookies.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json
import org.slf4j.LoggerFactory
import java.util.concurrent.ConcurrentHashMap

class ClientFactory(private val userAgentProvider: UserAgentProvider = UserAgentProvider()) {

    private val logger = LoggerFactory.getLogger(ClientFactory::class.java)
    private val clientPool = ConcurrentHashMap<String, HttpClient>()

    private fun createClient(userAgent: String): HttpClient {
        return HttpClient(CIO) {
            followRedirects = false
            install(DefaultRequest) {
                header(HttpHeaders.UserAgent, userAgent)
            }
            install(ContentNegotiation) {
                json(Json {
                    ignoreUnknownKeys = true
                })
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = 10000
                socketTimeoutMillis = 15000
            }
        }
    }

    fun getSingle(): HttpClient {
        val userAgent = userAgentProvider.getRotating()
        return clientPool.computeIfAbsent(userAgent) { 
            logger.debug("Creating new client with User-Agent: ${userAgent.take(50)}...")
            createClient(userAgent) 
        }
    }

    fun createDisposable(): HttpClient {
        val userAgent = userAgentProvider.getRandom()
        logger.debug("Creating disposable client with User-Agent: ${userAgent.take(50)}...")
        return HttpClient(CIO) {
            followRedirects = false
            install(HttpCookies)
            install(DefaultRequest) {
                header(HttpHeaders.UserAgent, userAgent)
            }
            install(ContentNegotiation) {
                json(Json { ignoreUnknownKeys = true })
            }
            install(HttpTimeout) {
                requestTimeoutMillis = 15000
                connectTimeoutMillis = 10000
                socketTimeoutMillis = 15000
            }
        }
    }

    fun close() {
        try {
            clientPool.values.forEach { client ->
                try {
                    client.close()
                } catch (e: Exception) {
                    logger.error("Error closing individual client", e)
                }
            }
            clientPool.clear()
            logger.info("All HttpClients closed (${clientPool.size} clients)")
        } catch (e: Exception) {
            logger.error("Error closing HttpClients", e)
        }
    }
}