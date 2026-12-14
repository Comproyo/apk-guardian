package com.apkguardian

import com.apkguardian.core.backup.BackupCodec
import com.apkguardian.core.backup.BackupData
import com.apkguardian.core.backup.DecodedBackup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackupCodecTest {
    private val data = BackupData(
        theme = "DARK",
        periodic = true,
        notifications = false,
        childAllowed = setOf("com.whatsapp", "com.android.chrome"),
        webBlocked = setOf("malo.example", "otro.example"),
        webAllowed = setOf("bueno.example"),
        webSources = setOf("urlhaus"),
    )

    private fun errorOf(text: String): String {
        val result = BackupCodec.decode(text)
        assertTrue("debería ser un error: $result", result is DecodedBackup.Error)
        return (result as DecodedBackup.Error).message
    }

    @Test fun ida_y_vuelta_conserva_los_datos() {
        val text = BackupCodec.encode(data, 1234L, "0.8.0")
        val result = BackupCodec.decode(text)
        assertTrue(result is DecodedBackup.Ok)
        result as DecodedBackup.Ok
        assertEquals(data, result.data)
        assertEquals(1234L, result.createdAt)
        assertEquals("0.8.0", result.appVersion)
    }

    @Test fun no_guarda_nada_del_pin() {
        val text = BackupCodec.encode(data, 1L, "0.8.0").lowercase()
        assertFalse(text.contains("pin"))
        assertFalse(text.contains("emergen"))
        assertFalse(text.contains("hash"))
    }

    @Test fun rechaza_una_copia_modificada() {
        val text = BackupCodec.encode(data, 1L, "0.8.0").replace("malo.example", "nuevo.example")
        assertTrue(errorOf(text).contains("integridad"))
    }

    @Test fun rechaza_una_version_mas_nueva() {
        val text = BackupCodec.encode(data, 1L, "0.8.0").replace("\"version\": 1", "\"version\": 99")
        assertTrue(errorOf(text).contains("más nueva"))
    }

    @Test fun rechaza_datos_no_validos() {
        val base = BackupCodec.encode(data, 1L, "0.8.0")
        assertTrue(errorOf(base.replace("malo.example", "no valido")).contains("lista negra"))
        assertTrue(errorOf(base.replace("com.whatsapp", "!!")).contains("apps permitidas"))
        assertTrue(errorOf(base.replace("DARK", "ROJO")).contains("tema"))
        assertTrue(errorOf(base.replace("urlhaus", "inventada")).contains("listas"))
    }

    @Test fun rechaza_archivos_que_no_son_copias() {
        assertTrue(errorOf("esto no es json").contains("no es una copia"))
        assertTrue(errorOf("{\"format\":\"otra-cosa\"}").contains("no es una copia"))
        assertTrue(errorOf("x".repeat(BackupCodec.MAX_BYTES + 1)).contains("demasiado grande"))
    }

    @Test fun la_huella_no_depende_del_orden() {
        val a = data.copy(childAllowed = setOf("a.b", "c.d"))
        val b = data.copy(childAllowed = linkedSetOf("c.d", "a.b"))
        assertEquals(BackupCodec.checksum(BackupCodec.canonical(a)), BackupCodec.checksum(BackupCodec.canonical(b)))
    }
}
