package com.apkguardian

import com.apkguardian.core.security.EmergencyCode
import com.apkguardian.core.security.PinPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PinPolicyTest {
    @Test fun formatoValido() {
        assertTrue(PinPolicy.isValidFormat("385217"))
        assertFalse(PinPolicy.isValidFormat("12345"))
        assertFalse(PinPolicy.isValidFormat("12345a"))
    }

    @Test fun rechazaPinSimples() {
        listOf("111111", "123456", "654321", "121212", "123123").forEach {
            assertTrue("$it debería ser débil", PinPolicy.isWeak(it))
        }
    }

    @Test fun aceptaPinNoTriviales() {
        assertFalse(PinPolicy.isWeak("385217"))
        assertFalse(PinPolicy.isWeak("904216"))
    }

    @Test fun codigoDeEmergencia() {
        val code = EmergencyCode.generate()
        assertEquals(16, code.length)
        assertTrue(code.all { it.isUpperCase() || it.isDigit() })
        assertEquals("ABCD-EFGH-JKMN-PQRS", EmergencyCode.format("ABCDEFGHJKMNPQRS"))
        assertEquals("ABCDEFGH1234", EmergencyCode.normalize("abcd-efgh 1234"))
    }
}
