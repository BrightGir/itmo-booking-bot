package ru.bright.security

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Test

class TokenEncryptionTest {

    @Test
    fun `should encrypt and decrypt data correctly`() {
        val originalData = "my-secret-token-12345"

        val encrypted = TokenEncryption.encrypt(originalData)
        val decrypted = TokenEncryption.decrypt(encrypted)

        assertEquals(originalData, decrypted)
        assertNotEquals(originalData, encrypted)
    }

    @Test
    fun `should produce different encrypted values for same input`() {
        val data = "test-token"

        val encrypted1 = TokenEncryption.encrypt(data)
        val encrypted2 = TokenEncryption.encrypt(data)

        assertNotEquals(encrypted1, encrypted2)
    }

    @Test
    fun `should handle empty string`() {
        val empty = ""

        val encrypted = TokenEncryption.encrypt(empty)
        val decrypted = TokenEncryption.decrypt(encrypted)

        assertEquals(empty, decrypted)
    }

    @Test
    fun `should handle long strings`() {
        val longString = "a".repeat(10000)

        val encrypted = TokenEncryption.encrypt(longString)
        val decrypted = TokenEncryption.decrypt(encrypted)

        assertEquals(longString, decrypted)
    }

    @Test
    fun `should handle special characters`() {
        val specialChars = "!@#$%^&*()_+-=[]{}|;:',.<>?/~`абвгдеёжзийклмнопрстуфхцчшщъыьэюя"

        val encrypted = TokenEncryption.encrypt(specialChars)
        val decrypted = TokenEncryption.decrypt(encrypted)

        assertEquals(specialChars, decrypted)
    }
}
