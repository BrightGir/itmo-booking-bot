package ru.bright.model

import kotlinx.serialization.Serializable

@Serializable
data class UserState<US : BaseUserSession>(val stateType: StateType = StateType.None,
                                           val userSession: US? = null) {
}

@Serializable
sealed class StateType {

    @Serializable
    data object None : StateType()

    @Serializable
    data object LoginCommand : StateType()

    @Serializable
    data object StartCommand : StateType()

    @Serializable
    data object ShowCommand : StateType()

    @Serializable
    data object BookCommand : StateType()

    @Serializable
    data object DelBookCommand : StateType()

    @Serializable
    data object BookingsCommand : StateType()

    @Serializable
    data object LogoutCommand : StateType()

    @Serializable
    data object UserCommand : StateType()

    @Serializable
    data object WaitingLogin : StateType()
}