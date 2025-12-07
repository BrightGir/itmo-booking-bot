package ru.bright.db

import org.jetbrains.exposed.sql.ResultRow
import org.jetbrains.exposed.sql.Table
import ru.bright.model.UserSession
import ru.bright.json
import ru.bright.model.UserState
import ru.bright.security.TokenEncryption

object UserStateEntity : Table("user_states") {

    val userId = long("user_id")
    override val primaryKey = PrimaryKey(userId)
    val stateJson = text("state_json")
    val lastActivity = long("last_activity").default(System.currentTimeMillis())

    fun ResultRow.toUserState(): UserState<UserSession> {
        val jsonString = this[UserStateEntity.stateJson]
        val state = json.decodeFromString<UserState<UserSession>>(jsonString)
        
        return state.userSession?.let { session ->
            try {
                state.copy(
                    userSession = session.copy(
                        accessToken = TokenEncryption.decrypt(session.accessToken),
                        refreshToken = TokenEncryption.decrypt(session.refreshToken)
                    )
                )
            } catch (e: Exception) {
                state
            }
        } ?: state
    }

    fun ResultRow.userId(): Long {
        return this[UserStateEntity.userId]
    }

    fun ResultRow.lastActivity(): Long {
        return this[UserStateEntity.lastActivity]
    }

}