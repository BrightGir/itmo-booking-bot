package ru.bright.service.defaults

import ru.bright.service.messages.MessageProvider
import java.text.MessageFormat
import java.util.*

class DefaultMessageProvider(baseName: String, locale: Locale = Locale.getDefault()) : MessageProvider {

    private val resourceBundle: ResourceBundle = ResourceBundle.getBundle(baseName, locale)

    override fun getMessage(key: String): String {
        return try {
            resourceBundle.getString(key)
        } catch (e: Exception) {
            System.err.println("Error while localize ${e.message}")
            key
        }
    }

    override fun getMessage(key: String, vararg args: Any): String {
        return try {
            MessageFormat.format(resourceBundle.getString(key), *args)
        } catch (e: Exception) {
            System.err.println("Error while localize ${e.message}")
            key
        }
    }

}