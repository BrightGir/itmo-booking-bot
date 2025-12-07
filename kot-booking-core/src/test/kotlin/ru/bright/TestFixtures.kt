package ru.bright

import ru.bright.model.BaseUserSession

data class TestUserSession(
    val id: Long,
    override val isAuthenticated: Boolean = false,
    val customDisplayInfo: String? = null
) : BaseUserSession() {
    override val displayInfo: String = customDisplayInfo ?: "User $id (auth: $isAuthenticated)"
}
