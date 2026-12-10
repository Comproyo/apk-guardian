package com.apkguardian

import com.apkguardian.core.apps.AnalysisContext
import com.apkguardian.core.apps.AppFacts
import com.apkguardian.core.apps.InstallSource
import com.apkguardian.core.apps.InstallSourceClassifier
import com.apkguardian.core.apps.RiskAnalyzer
import com.apkguardian.core.apps.RiskLevel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskAnalyzerTest {

    private fun facts(
        label: String = "Mi App",
        pkg: String = "com.ejemplo.miapp",
        source: InstallSource = InstallSource.GOOGLE_PLAY,
        system: Boolean = false,
        permissions: List<String> = emptyList(),
        binds: Set<String> = emptySet(),
        certs: List<String> = listOf("AA:BB"),
        known: Boolean = true,
    ) = AppFacts(
        packageName = pkg, label = label, versionName = "1.0", versionCode = 1,
        isSystem = system, installer = null, initiator = null, source = source,
        firstInstall = 0, lastUpdate = 0, permissions = permissions, permissionsKnown = known,
        bindPermissions = binds, certSha256 = certs,
    )

    private fun p(name: String) = "android.permission.$name"

    @Test fun sinInformacion() {
        val result = RiskAnalyzer.assess(facts(known = false, certs = emptyList()))
        assertEquals(RiskLevel.SIN_INFORMACION, result.level)
    }

    @Test fun appDelSistemaEsRiesgoBajo() {
        val result = RiskAnalyzer.assess(
            facts(system = true, source = InstallSource.SISTEMA, permissions = listOf(p("READ_SMS")))
        )
        assertEquals(RiskLevel.BAJO, result.level)
    }

    @Test fun appDeTiendaConPocosPermisosEsBaja() {
        val result = RiskAnalyzer.assess(facts(permissions = listOf(p("CAMERA"))))
        assertEquals(RiskLevel.BAJO, result.level)
    }

    @Test fun appDeTiendaConPermisosHabitualesNoPasaDeBajo() {
        val result = RiskAnalyzer.assess(
            facts(permissions = listOf(p("READ_CONTACTS"), p("RECORD_AUDIO"), p("CAMERA"), p("ACCESS_FINE_LOCATION"), p("READ_PHONE_STATE")))
        )
        assertEquals(RiskLevel.BAJO, result.level)
    }

    @Test fun appDeTiendaConPermisosMuyPesadosEsMedia() {
        val result = RiskAnalyzer.assess(
            facts(
                permissions = listOf(p("READ_SMS"), p("REQUEST_INSTALL_PACKAGES")),
                binds = setOf(p("BIND_ACCESSIBILITY_SERVICE")),
            )
        )
        assertEquals(RiskLevel.MEDIO, result.level)
    }

    @Test fun appManualConPermisosPeligrososEsAlta() {
        val result = RiskAnalyzer.assess(
            facts(
                source = InstallSource.ARCHIVO_APK,
                permissions = listOf(p("READ_SMS"), p("REQUEST_INSTALL_PACKAGES")),
                binds = setOf(p("BIND_ACCESSIBILITY_SERVICE")),
            )
        )
        assertEquals(RiskLevel.ALTO, result.level)
        assertTrue(result.indicators.any { it.weight > 0 })
    }

    @Test fun firmaDistintaEsAltaAunqueSeaDeTienda() {
        val result = RiskAnalyzer.assess(
            facts(certs = listOf("AA:BB")),
            AnalysisContext(installedCerts = setOf("CC:DD")),
        )
        assertEquals(RiskLevel.ALTO, result.level)
    }

    @Test fun firmaIgualNoSubeElRiesgo() {
        val result = RiskAnalyzer.assess(
            facts(certs = listOf("AA:BB")),
            AnalysisContext(installedCerts = setOf("AA:BB")),
        )
        assertNotEquals(RiskLevel.ALTO, result.level)
    }

    @Test fun nombreSuplantadoSumaIndicios() {
        val result = RiskAnalyzer.assess(
            facts(label = "WhatsApp Plus", pkg = "com.falso.wa", source = InstallSource.ARCHIVO_APK)
        )
        assertTrue(result.level == RiskLevel.MEDIO || result.level == RiskLevel.ALTO)
    }

    @Test fun clasificaElOrigenDeInstalacion() {
        assertEquals(InstallSource.GOOGLE_PLAY, InstallSourceClassifier.classify("com.android.vending", false))
        assertEquals(InstallSource.ARCHIVO_APK, InstallSourceClassifier.classify("com.google.android.packageinstaller", false))
        assertEquals(InstallSource.ADB, InstallSourceClassifier.classify("com.android.shell", false))
        assertEquals(InstallSource.SISTEMA, InstallSourceClassifier.classify(null, true))
        assertEquals(InstallSource.DESCONOCIDA, InstallSourceClassifier.classify(null, false))
        assertEquals(InstallSource.OTRA_APP, InstallSourceClassifier.classify("com.whatsapp", false))
    }
}
