package com.hexaro.sandboxid.core

import java.net.URI
import java.nio.ByteBuffer
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec
import kotlin.math.pow

data class TotpCode(
    val code: String,
    val secondsRemaining: Int,
    val period: Int
)

object TotpGenerator {
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"

    fun parseSecret(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return ""
        if (trimmed.startsWith("otpauth://", ignoreCase = true)) {
            return runCatching {
                val uri = URI(trimmed)
                val query = uri.rawQuery ?: return@runCatching ""
                query.split("&")
                    .mapNotNull { param ->
                        val parts = param.split("=", limit = 2)
                        if (parts.size == 2 && parts[0].equals("secret", ignoreCase = true)) parts[1] else null
                    }
                    .firstOrNull()
                    ?.uppercase()
                    ?.filter { it in BASE32_ALPHABET }
                    .orEmpty()
            }.getOrDefault("")
        }
        return trimmed.uppercase().filter { it in BASE32_ALPHABET }
    }

    fun generate(
        rawSecret: String,
        epochSeconds: Long = System.currentTimeMillis() / 1000L,
        period: Int = 30,
        digits: Int = 6
    ): TotpCode? {
        val cleanSecret = parseSecret(rawSecret)
        if (cleanSecret.length < 8) return null
        val keyBytes = decodeBase32(cleanSecret) ?: return null
        if (keyBytes.isEmpty()) return null

        val counter = epochSeconds / period
        val counterBytes = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(keyBytes, "HmacSHA1"))
        val hash = mac.doFinal(counterBytes)

        val offset = hash.last().toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)

        val mod = 10.0.pow(digits).toInt()
        val otp = (binary % mod).toString().padStart(digits, '0')
        val remaining = period - (epochSeconds % period).toInt()
        return TotpCode(code = otp, secondsRemaining = remaining, period = period)
    }

    private fun decodeBase32(input: String): ByteArray? {
        var buffer = 0
        var bitsLeft = 0
        val out = ArrayList<Byte>(input.length * 5 / 8)
        for (ch in input) {
            val value = BASE32_ALPHABET.indexOf(ch)
            if (value < 0) return null
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                out.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return out.toByteArray()
    }
}
