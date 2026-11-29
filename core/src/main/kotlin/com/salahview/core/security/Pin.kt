package com.salahview.core.security

import java.security.MessageDigest
import java.security.SecureRandom

/** Salted SHA-256 for the local admin PIN (4–8 digits). Constant-time comparison. */
object Pin {
    private val random = SecureRandom()

    fun isValidFormat(pin: String) = pin.length in 4..8 && pin.all(Char::isDigit)

    fun newSalt(): String = ByteArray(16).also(random::nextBytes).toHex()

    fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest("$salt:$pin".toByteArray(Charsets.UTF_8)).toHex()

    fun verify(pin: String, salt: String, expectedHash: String): Boolean {
        if (expectedHash.isBlank()) return true
        return MessageDigest.isEqual(hash(pin, salt).toByteArray(), expectedHash.toByteArray())
    }

    fun newPairingCode(): String = (0 until 6).joinToString("") { random.nextInt(10).toString() }

    fun newToken(): String = ByteArray(24).also(random::nextBytes).toHex()

    private fun ByteArray.toHex() = joinToString("") { "%02x".format(it) }
}
