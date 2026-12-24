package com.example.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Locale

object AuthSecurity {
    private val random = SecureRandom()

    fun generateSaltHex(byteCount: Int = 16): String {
        val bytes = ByteArray(byteCount)
        random.nextBytes(bytes)
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(secret: String, saltHex: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val input = "$saltHex:$secret".toByteArray(Charsets.UTF_8)
        return digest.digest(input).joinToString("") { "%02x".format(it) }
    }

    fun verifySecret(secret: String, saltHex: String, expectedHashHex: String): Boolean {
        val actualBytes = hashSecret(secret, saltHex).toByteArray(Charsets.UTF_8)
        val expectedBytes = expectedHashHex.toByteArray(Charsets.UTF_8)
        return MessageDigest.isEqual(actualBytes, expectedBytes)
    }

    fun generateShopCode(county: String, businessName: String): String {
        val cityPrefix = county
            .uppercase(Locale.US)
            .filter { it.isLetter() }
            .take(3)
            .ifBlank {
                businessName.uppercase(Locale.US).filter { it.isLetter() }.take(3).ifBlank { "KEN" }
            }
        val num = 1000 + random.nextInt(9000)
        return "ZYN-$cityPrefix-$num"
    }

    fun isValidIdentifier(value: String): Boolean {
        val trimmed = value.trim()
        if (trimmed.isEmpty()) return false
        val digits = trimmed.filter { it.isDigit() }
        return (trimmed.contains("@") && trimmed.contains(".")) || digits.length >= 9
    }
}
