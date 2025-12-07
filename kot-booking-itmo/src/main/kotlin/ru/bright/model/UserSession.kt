package ru.bright.model

import kotlinx.serialization.Serializable

@Serializable
data class UserSession(val userChatId: Long,
                       val accessToken: String,
                       val refreshToken: String,
                       val expiresAt: Long,
                       override val isAuthenticated: Boolean) : BaseUserSession() {

    override val displayInfo: String
        get() = "isAuthenticated = $isAuthenticated"

}