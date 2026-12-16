package com.hexaro.sandboxid.core

import com.hexaro.sandboxid.model.PersonaPreset
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PersonaGeneratorTest {
    @Test
    fun generatesHumanHexaroEmailAndAvoidsCollisions() {
        val used = mutableSetOf("tunde.kazeem10@hexaro.name.ng")
        val email = PersonaGenerator.generateUniqueEmail("Tunde", "Kazeem") { it in used }
        assertTrue(email.endsWith("@hexaro.name.ng"))
        assertTrue(email.startsWith("tunde.kazeem"))
        assertFalse(email in used)
    }

    @Test
    fun generatesPasswordWithRequiredCharacterClasses() {
        val pw = PersonaGenerator.generatePassword(length = 20, includeSymbols = true)
        assertTrue(pw.length == 20)
        assertTrue(pw.any { it.isUpperCase() })
        assertTrue(pw.any { it.isLowerCase() })
        assertTrue(pw.any { it.isDigit() })
        assertTrue(pw.any { !it.isLetterOrDigit() })
    }

    @Test
    fun generatesAllPresetsCleanly() {
        PersonaPreset.entries.forEach { preset ->
            val p = PersonaGenerator.generatePersona(preset = preset, serviceName = "GitHub")
            assertTrue(p.email.endsWith("@hexaro.name.ng"))
            assertTrue(p.password.length >= 16)
            assertTrue(p.serviceName == "GitHub")
        }
    }
}
