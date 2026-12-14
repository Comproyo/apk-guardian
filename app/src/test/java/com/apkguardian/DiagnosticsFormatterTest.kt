package com.apkguardian

import com.apkguardian.core.compatibility.DiagnosticItem
import com.apkguardian.core.compatibility.DiagnosticsFormatter
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SemVer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DiagnosticsFormatterTest {
    @Test fun elInformeIncluyeLoEsencial() {
        val text = DiagnosticsFormatter.report(
            appVersion = "0.8.0",
            generatedAt = "hoy",
            device = listOf("Modelo" to "SM-X"),
            items = listOf(
                DiagnosticItem("PIN", ProtectionStatus.ACTIVADA, "Se pide al abrir."),
                DiagnosticItem("Device Owner", ProtectionStatus.REQUIERE_DEVICE_OWNER, ""),
            ),
        )
        assertTrue(text.contains("Versión de la app: 0.8.0"))
        assertTrue(text.contains("- Modelo: SM-X"))
        assertTrue(text.contains("- PIN: ACTIVADA"))
        assertTrue(text.contains("    Se pide al abrir."))
        assertTrue(text.contains("- Device Owner: REQUIERE DEVICE OWNER"))
        assertFalse(text.contains("    \n"))
    }

    @Test fun versionadoSemantico() {
        assertEquals(SemVer(0, 8, 0), SemVer.parse("v0.8.0"))
        assertEquals(SemVer(1, 2, 3), SemVer.parse("1.2.3-beta"))
        assertNull(SemVer.parse("1.2"))
        assertNull(SemVer.parse("abc"))
        assertTrue(SemVer.parse("0.10.0")!! > SemVer.parse("0.9.9")!!)
        assertTrue(SemVer.parse("1.0.0")!! > SemVer.parse("0.99.99")!!)
        assertEquals("0.8.0", SemVer(0, 8, 0).toString())
        assertNotNull(SemVer.parse(" 2.0.0 "))
    }
}
