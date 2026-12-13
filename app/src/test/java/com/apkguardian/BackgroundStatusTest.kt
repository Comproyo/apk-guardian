package com.apkguardian

import com.apkguardian.core.background.BackgroundStatus
import com.apkguardian.core.background.BatteryGuide
import com.apkguardian.core.compatibility.ProtectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundStatusTest {
    private val now = 10L * 24 * 60 * 60 * 1000
    private val hour = 60L * 60 * 1000

    @Test fun apagadaEsDesactivada() {
        val r = BackgroundStatus.evaluate(false, now - hour, now, false, true)
        assertEquals(ProtectionStatus.DESACTIVADA, r.status)
    }

    @Test fun sinEjecutarEsNoVerificada() {
        val r = BackgroundStatus.evaluate(true, null, now, false, true)
        assertEquals(ProtectionStatus.NO_VERIFICADA, r.status)
    }

    @Test fun ejecucionRecienteEsActivada() {
        val r = BackgroundStatus.evaluate(true, now - 30 * 60 * 1000, now, true, false)
        assertEquals(ProtectionStatus.ACTIVADA, r.status)
        assertTrue(r.detail.contains("30 min"))
    }

    @Test fun antiguaConFabricanteAgresivoEsLimitada() {
        val r = BackgroundStatus.evaluate(true, now - 6 * hour, now, true, false)
        assertEquals(ProtectionStatus.LIMITADA_FABRICANTE, r.status)
    }

    @Test fun antiguaSinOptimizacionNoCulpaAlFabricante() {
        assertEquals(ProtectionStatus.NO_VERIFICADA, BackgroundStatus.evaluate(true, now - 6 * hour, now, false, false).status)
        assertEquals(ProtectionStatus.NO_VERIFICADA, BackgroundStatus.evaluate(true, now - 6 * hour, now, true, true).status)
    }

    @Test fun formatoDeTiempo() {
        assertEquals("menos de un minuto", BackgroundStatus.ago(10_000))
        assertEquals("5 min", BackgroundStatus.ago(5 * 60_000))
        assertEquals("3 h", BackgroundStatus.ago(3 * hour))
        assertEquals("3 días", BackgroundStatus.ago(72 * hour))
    }

    @Test fun guiaPorFabricante() {
        assertEquals("Samsung", BatteryGuide.titleFor("samsung"))
        assertEquals("Xiaomi, Redmi y POCO", BatteryGuide.titleFor("Xiaomi"))
        assertEquals("Xiaomi, Redmi y POCO", BatteryGuide.titleFor("POCO"))
        assertEquals("Huawei y Honor", BatteryGuide.titleFor("HONOR"))
        assertEquals("Tu teléfono", BatteryGuide.titleFor("FabricanteRaro"))
        listOf("samsung", "xiaomi", "huawei", "oppo", "motorola", "sony", "otro").forEach {
            assertTrue(BatteryGuide.stepsFor(it).isNotEmpty())
        }
    }
}
