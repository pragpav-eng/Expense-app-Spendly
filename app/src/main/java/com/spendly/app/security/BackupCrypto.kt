package com.spendly.app.security

import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Password-based encryption for backup files so a backup copied to Drive / WhatsApp / a PC
 * is useless without the password.
 *
 * Format: "SPND" | version(1) | salt(16) | iv(12) | AES-256-GCM ciphertext+tag
 * Key: PBKDF2-HMAC-SHA256, 210 000 iterations (OWASP 2023+ recommendation).
 */
object BackupCrypto {
    private val MAGIC = "SPND".toByteArray()
    private const val VERSION: Byte = 1
    private const val ITERATIONS = 210_000

    class WrongPasswordException : Exception("Wrong password or corrupted backup")

    fun encrypt(plain: ByteArray, password: CharArray): ByteArray {
        val rnd = SecureRandom()
        val salt = ByteArray(16).also(rnd::nextBytes)
        val iv = ByteArray(12).also(rnd::nextBytes)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, derive(password, salt), GCMParameterSpec(128, iv))
        c.updateAAD(MAGIC)
        return MAGIC + byteArrayOf(VERSION) + salt + iv + c.doFinal(plain)
    }

    fun decrypt(data: ByteArray, password: CharArray): ByteArray {
        if (data.size < 33 || !data.copyOfRange(0, 4).contentEquals(MAGIC)) throw WrongPasswordException()
        val salt = data.copyOfRange(5, 21)
        val iv = data.copyOfRange(21, 33)
        return try {
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, derive(password, salt), GCMParameterSpec(128, iv))
            c.updateAAD(MAGIC)
            c.doFinal(data, 33, data.size - 33)
        } catch (e: Exception) {
            throw WrongPasswordException()
        }
    }

    private fun derive(password: CharArray, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password, salt, ITERATIONS, 256)
        val key = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        spec.clearPassword()
        return SecretKeySpec(key, "AES")
    }
}
