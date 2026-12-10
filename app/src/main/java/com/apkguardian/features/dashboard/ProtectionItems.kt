package com.apkguardian.features.dashboard

import android.content.Context
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.security.AuthState
import com.apkguardian.navigation.Routes

/** Interruptor que realmente activa o desactiva la protección. */
data class ToggleSpec(val checked: Boolean, val onChange: (Boolean) -> Unit)

data class ProtectionItem(
    val title: String,
    val detail: String,
    val status: ProtectionStatus,
    val route: String,
    val toggle: ToggleSpec? = null,
)

/**
 * Solo se marca algo como ACTIVADA si se verifica de verdad.
 * Solo los módulos ya construidos tienen interruptor; el resto indica su etapa.
 */
fun buildProtectionItems(
    context: Context,
    auth: AuthState,
    realtimeVerified: Boolean,
    onTogglePin: (Boolean) -> Unit,
): List<ProtectionItem> {
    val owner = SystemChecks.isDeviceOwner(context)
    val pinActive = auth.hasPin && auth.requireOnOpen
    return listOf(
        ProtectionItem(
            title = "PIN de administrador",
            detail = when {
                !auth.hasPin -> "Aún no hay PIN. Actívalo para proteger la app."
                auth.requireOnOpen -> "Se pide el PIN al abrir la aplicación."
                else -> "PIN guardado, pero no se pide al abrir."
            },
            status = if (pinActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.PIN,
            toggle = ToggleSpec(checked = pinActive, onChange = onTogglePin),
        ),
        ProtectionItem(
            title = "Administración avanzada (Device Owner)",
            detail = if (owner) "APK Guardian es propietario del dispositivo."
            else "Necesaria para el bloqueo real de instalaciones. No se puede activar con un interruptor.",
            status = if (owner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            route = Routes.DIAGNOSTICS,
        ),
        ProtectionItem(
            title = "Supervisión de instalaciones",
            detail = "Se revisa al abrir la app. Aviso en tiempo real: " +
                if (realtimeVerified) "verificado." else "sin verificar todavía.",
            status = if (realtimeVerified) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_VERIFICADA,
            route = Routes.INSTALL_BLOCK,
        ),
        ProtectionItem(
            title = "Bloqueo de instalaciones",
            detail = "Requiere Device Owner. Se prepara en la Etapa 5.",
            status = if (owner) ProtectionStatus.NO_VERIFICADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            route = Routes.INSTALL_BLOCK,
        ),
        ProtectionItem(
            title = "Control de Play Store",
            detail = "Bloquear requiere Device Owner. Hay una guía de controles parentales.",
            status = if (owner) ProtectionStatus.NO_VERIFICADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            route = Routes.PLAY_STORE,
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
