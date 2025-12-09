package ru.bright.security

import org.slf4j.LoggerFactory
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object TokenEncryption {
    private val logger = LoggerFactory.getLogger(TokenEncryption::class.java)
    
    private const val ALGORITHM = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BIT = 128
    private const val IV_LENGTH_BYTE = 12
    
    private val secretKey: SecretKeySpec by lazy {
        val keyString = System.getenv("ENCRYPTION_KEY") ?: run {
            logger.warn("ENCRYPTION_KEY not set, using default key.")
            "change-change-changechange-32bytes"
        }
        
        val keyBytes = if (keyString.length >= 32) {
            keyString.substring(0, 32).toByteArray()
        } else {
            keyString.padEnd(32, '0').toByteArray()
        }
        
        SecretKeySpec(keyBytes, "AES")
    }
    
    fun encrypt(data: String): String {
        if(isEncrypted(data)) return data
        return try {
            val iv = ByteArray(IV_LENGTH_BYTE)
            SecureRandom().nextBytes(iv)
            
            val cipher = Cipher.getInstance(ALGORITHM)
            val parameterSpec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
            cipher.init(Cipher.ENCRYPT_MODE, secretKey, parameterSpec)
            
            val encryptedData = cipher.doFinal(data.toByteArray())
            val combined = iv + encryptedData
            
            Base64.getEncoder().encodeToString(combined)
        } catch (e: Exception) {
            logger.error("Failed to encrypt data", e)
            throw SecurityException("Encryption failed", e)
        }
    }
    
    fun decrypt(encryptedData: String): String {
        if (!isEncrypted(encryptedData)) {
            logger.debug("Data is not encrypted (legacy format), returning as is")
            return encryptedData
        }
        
        return try {
            val combined = Base64.getDecoder().decode(encryptedData)
            
            if (combined.size < IV_LENGTH_BYTE) {
                logger.warn("Data too short to be encrypted, returning as is")
                return encryptedData
            }
            
            val iv = combined.copyOfRange(0, IV_LENGTH_BYTE)
            val cipherText = combined.copyOfRange(IV_LENGTH_BYTE, combined.size)
            
            val cipher = Cipher.getInstance(ALGORITHM)
            val parameterSpec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, parameterSpec)
            
            val decryptedData = cipher.doFinal(cipherText)
            String(decryptedData)
        } catch (e: Exception) {
            logger.warn("Failed to decrypt data, returning as is (might be legacy format): ${e.message}")
            return encryptedData
        }
    }
    
    fun isEncrypted(data: String): Boolean {
        return try {
            val decoded = Base64.getDecoder().decode(data)
            decoded.size >= IV_LENGTH_BYTE + 16
        } catch (e: IllegalArgumentException) {
            false
        }
    }
}
