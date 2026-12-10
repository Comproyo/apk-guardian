package com.apkguardian.features.dashboard

import android.content.Context
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.navigation.Routes

data class ProtectionItem(
    val title: String,
    val detail: String,
    val status: ProtectionStatus,
    val route: String,
)

/**
 * Etapa 2: solo se marca algo como ACTIVADA si se verifica de verdad.
 * Los módulos aún no construidos figuran como NO VERIFICADA.
 */
fun buildProtectionItems(context: Context): List<ProtectionItem> {
    val owner = SystemChecks.isDeviceOwner(context)
    return listOf(
        ProtectionItem(
            title = "Administración avanzada (Device Owner)",
            detail = if (owner) "APK Guardian es propietario del dispositivo."
            else "Necesaria para el bloqueo real de instalaciones. No está activa.",
            status = if (owner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            route = Routes.DIAGNOSTICS,
        ),
        ProtectionItem(
            "PIN de administrador", "Se construye en la Etapa 3.",
            ProtectionStatus.NO_VERIFICADA, Routes.PIN,
        ),
        ProtectionItem(
            "Supervisión de instalaciones", "Se construye en la Etapa 4.",
            ProtectionStatus.NO_VERIFICADA, Routes.INSTALL_BLOCK,
        ),
        ProtectionItem(
            "Control de Play Store", "Se construye en la Etapa 4.",
            ProtectionStatus.NO_VERIFICADA, Routes.PLAY_STORE,
        ),
        ProtectionItem(
            "Protección USB y ADB", "Se construye en la Etapa 6.",
            ProtectionStatus.NO_VERIFICADA, Routes.USB_ADB,
        ),
        ProtectionItem(
            "Modo infantil", "Se construye en la Etapa 6.",
            ProtectionStatus.NO_VERIFICADA, Routes.CHILD_MODE,
        ),
        ProtectionItem(
            "Protección web", "Se construye en la Etapa 6.",
            ProtectionStatus.NO_VERIFICADA, Routes.WEB,
        ),
    )
}
