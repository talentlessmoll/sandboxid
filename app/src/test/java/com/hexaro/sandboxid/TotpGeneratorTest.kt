package com.hexaro.sandboxid.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class TotpGeneratorTest {
    @Test
    fun rfc6238KnownVectorMatches() {
        // Base32("12345678901234567890") = GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ
        val secret = "GEZDGNBVGY3TQOJQGEZDGNBVGY3TQOJQ"
        val result = TotpGenerator.generate(secret, epochSeconds = 59L, period = 30, digits = 8)
        assertNotNull(result)
        assertEquals("94287082", result!!.code)
    }

    @Test
    fun parsesOtpAuthUriCleanly() {
        val parsed = TotpGenerator.parseSecret("otpauth://totp/Example:alice@hexaro.name.ng?secret=JBSWY3DPEHPK3PXP&issuer=Example")
        assertEquals("JBSWY3DPEHPK3PXP", parsed)
    }
}
