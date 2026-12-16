package com.hexaro.sandboxid.core

import android.util.Base64
import com.hexaro.sandboxid.model.HexVaultBackup
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

@Serializable
private data class EncryptedVaultEnvelope(
    val format: String = "HEXVAULT_V1",
    val iterations: Int = 120_000,
    val saltB64: String,
    val ivB64: String,
    val cipherB64: String
)

object HexVaultCrypto {
    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }
    private val rng = SecureRandom()

    fun encryptBackup(backup: HexVaultBackup, password: String): String {
        require(password.isNotEmpty()) { "Backup password cannot be empty" }
        val salt = ByteArray(16).also { rng.nextBytes(it) }
        val iv = ByteArray(12).also { rng.nextBytes(it) }
        val iterations = 120_000
        val key = deriveKey(password, salt, iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plaintext = json.encodeToString(backup).toByteArray(Charsets.UTF_8)
        val ciphertext = cipher.doFinal(plaintext)

        val envelope = EncryptedVaultEnvelope(
            iterations = iterations,
            saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP),
            ivB64 = Base64.encodeToString(iv, Base64.NO_WRAP),
            cipherB64 = Base64.encodeToString(ciphertext, Base64.NO_WRAP)
        )
        return json.encodeToString(envelope)
    }

    fun decryptBackup(rawContent: String, password: String): HexVaultBackup {
        require(password.isNotEmpty()) { "Backup password cannot be empty" }
        val envelope = json.decodeFromString<EncryptedVaultEnvelope>(rawContent)
        require(envelope.format == "HEXVAULT_V1") { "Unsupported .hexvault format" }

        val salt = Base64.decode(envelope.saltB64, Base64.NO_WRAP)
        val iv = Base64.decode(envelope.ivB64, Base64.NO_WRAP)
        val ciphertext = Base64.decode(envelope.cipherB64, Base64.NO_WRAP)
        val key = deriveKey(password, salt, envelope.iterations)

        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        val plaintext = cipher.doFinal(ciphertext).toString(Charsets.UTF_8)
        return json.decodeFromString<HexVaultBackup>(plaintext)
    }

    private fun deriveKey(password: String, salt: ByteArray, iterations: Int): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, iterations, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        val bytes = factory.generateSecret(spec).encoded
        return SecretKeySpec(bytes, "AES")
    }
}
