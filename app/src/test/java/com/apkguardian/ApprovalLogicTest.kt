package com.apkguardian

import com.apkguardian.core.apps.ApprovalLogic
import com.apkguardian.core.apps.InstalledApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ApprovalLogicTest {
    private val apps = listOf(
        InstalledApp("a.vieja", "Vieja", 100),
        InstalledApp("b.nueva", "Nueva", 500),
        InstalledApp("c.mas.nueva", "Más nueva", 900),
        InstalledApp("d.permitida", "Permitida", 600),
        InstalledApp("e.revisada", "Revisada", 700),
    )

    @Test fun ignoraLasAnterioresAlPuntoDePartida() {
        val result = ApprovalLogic.pending(apps, emptySet(), emptySet(), 200)
        assertTrue(result.none { it.packageName == "a.vieja" })
    }

    @Test fun excluyePermitidasYRevisadas() {
        val result = ApprovalLogic.pending(apps, setOf("d.permitida"), setOf("e.revisada"), 200)
        assertEquals(listOf("c.mas.nueva", "b.nueva"), result.map { it.packageName })
    }

    @Test fun ordenaLasMasRecientesPrimero() {
        val result = ApprovalLogic.pending(apps, emptySet(), emptySet(), 200)
        assertEquals("c.mas.nueva", result.first().packageName)
    }

    @Test fun sinNadaNuevoNoHayPendientes() {
        assertTrue(ApprovalLogic.pending(apps, emptySet(), emptySet(), 10_000).isEmpty())
    }
}
