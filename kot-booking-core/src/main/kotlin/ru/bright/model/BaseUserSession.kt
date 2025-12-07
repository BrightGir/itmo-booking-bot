package ru.bright.model

abstract class BaseUserSession() {

    abstract val isAuthenticated: Boolean
    abstract val displayInfo: String
}