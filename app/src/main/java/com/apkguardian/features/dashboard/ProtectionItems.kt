package com.apkguardian.features.dashboard

import android.content.Context
import android.os.Build
import android.os.UserManager
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.background.BackgroundStatus
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.web.WebProtectionState
import com.apkguardian.features.administration.AdminToggles
import com.apkguardian.features.parental.isChildHomeActive
import com.apkguardian.navigation.Routes

/** Estado de la revisión periódica que viene de las preferencias y del registro. */
data class BackgroundInfo(val enabled: Boolean, val lastRunMillis: Long?)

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
 * Solo se marca algo como ACTIVADA si Android lo confirma. Los módulos aún sin construir figuran
 * como NO VERIFICADA. Solo el PIN tiene interruptor aquí; los bloqueos del sistema se manejan
 * en Administración avanzada porque desactivarlos exige el PIN y una confirmación.
 */
fun buildProtectionItems(
    context: Context,
    auth: AuthState,
    realtimeVerified: Boolean,
    @Suppress("UNUSED_PARAMETER") refreshTick: Int,
    onTogglePin: (Boolean) -> Unit,
    adminToggles: AdminToggles?,
    background: BackgroundInfo,
    pendingApps: Int,
): List<ProtectionItem> {
    val dp = DevicePolicyController(context)
    val owner = dp.isDeviceOwner()
    val adminActive = dp.isAdminActive()
    val pinActive = auth.hasPin && auth.requireOnOpen
    val installRestricted = owner && (
        dp.hasRestriction(UserManager.DISALLOW_INSTALL_APPS) ||
            dp.hasRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES) ||
            dp.hasRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY)
        )
    val playRestricted = owner && dp.hasRestriction(UserManager.DISALLOW_INSTALL_APPS)
    val uninstallStrong = owner && dp.isUninstallProtected()
    val usb = SystemChecks.isUsbDebuggingEnabled(context)
    val debugBlocked = owner && dp.hasRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES)
    val childActive = isChildHomeActive(context)
    val webRunning = WebProtectionState.running.value
    val backgroundState = BackgroundStatus.evaluate(
        enabled = background.enabled,
        lastRunMillis = background.lastRunMillis,
        nowMillis = System.currentTimeMillis(),
        aggressiveManufacturer = SystemChecks.manufacturerMayLimitBackground(Build.MANUFACTURER.orEmpty()),
        ignoringBatteryOptimizations = SystemChecks.isIgnoringBatteryOptimizations(context),
    )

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
            else "No está activa. Abre para ver la guía y las alternativas.",
            status = if (owner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            route = Routes.ADMIN,
        ),
        ProtectionItem(
            title = "Supervisión de instalaciones",
            detail = "Se revisa al abrir la app. Aviso en tiempo real: " +
                if (realtimeVerified) "verificado." else "sin verificar todavía.",
            status = if (realtimeVerified) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_VERIFICADA,
            route = Routes.INSTALL_BLOCK,
        ),
        ProtectionItem(
            title = "Vigilancia en segundo plano",
            detail = backgroundState.detail,
            status = backgroundState.status,
            route = Routes.BACKGROUND,
        ),
        ProtectionItem(
            title = "Bloqueo de instalaciones",
            detail = when {
                !owner -> "Requiere Device Owner."
                installRestricted -> "Hay un bloqueo de instalaciones activo."
                else -> "Device Owner activo, pero ningún bloqueo encendido."
            },
            status = when {
                !owner -> ProtectionStatus.REQUIERE_DEVICE_OWNER
                installRestricted -> ProtectionStatus.ACTIVADA
                else -> ProtectionStatus.DESACTIVADA
            },
            route = Routes.ADMIN,
            toggle = if (owner && adminToggles != null) ToggleSpec(installRestricted, adminToggles.installBlock) else null,
        ),
        ProtectionItem(
            title = "Protección contra desinstalación",
            detail = when {
                uninstallStrong -> "Nivel fuerte: Android impide desinstalar APK Guardian."
                adminActive -> "Nivel básico: para desinstalar hay que desactivar antes el administrador."
                else -> "Sin protección. Actívala en Administración avanzada."
            },
            status = if (uninstallStrong || adminActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.ADMIN,
            toggle = if (adminToggles != null) ToggleSpec(uninstallStrong || adminActive, adminToggles.uninstall) else null,
        ),
        ProtectionItem(
            title = "Control de Play Store",
            detail = when {
                !owner -> "Bloquear requiere Device Owner. Hay una guía de controles parentales."
                playRestricted -> "Las instalaciones están bloqueadas, incluida Google Play."
                else -> "Device Owner activo, pero Google Play no está bloqueada."
            },
            status = when {
                !owner -> ProtectionStatus.REQUIERE_DEVICE_OWNER
                playRestricted -> ProtectionStatus.ACTIVADA
                else -> ProtectionStatus.DESACTIVADA
            },
            route = Routes.PLAY_STORE,
        ),
        ProtectionItem(
            title = "Protección USB y ADB",
            detail = when {
                debugBlocked -> "Android impide encender la depuración USB."
                usb == true -> "La depuración USB está encendida. Apágala si no la usas."
                owner -> "Device Owner activo, pero el bloqueo de depuración está apagado."
                else -> "Apagada hoy. Sin Device Owner no se puede impedir que la enciendan; los cambios se registran."
            },
            status = when {
                debugBlocked -> ProtectionStatus.ACTIVADA
                usb == true -> ProtectionStatus.DESACTIVADA
                owner -> ProtectionStatus.DESACTIVADA
                else -> ProtectionStatus.REQUIERE_DEVICE_OWNER
            },
            route = Routes.USB_ADB,
        ),
        ProtectionItem(
            title = "Modo infantil",
            detail = if (childActive) "La pantalla de inicio muestra solo las apps permitidas."
            else "Elige las apps permitidas y actívalo. Funciona con tus cuentas puestas.",
            status = if (childActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.CHILD_MODE,
        ),
        ProtectionItem(
            title = "Aprobación de apps nuevas",
            detail = if (pendingApps == 0) "Las apps nuevas quedan restringidas en el Modo infantil hasta que las apruebes."
            else "$pendingApps ${if (pendingApps == 1) "app nueva espera" else "apps nuevas esperan"} tu aprobación.",
            status = if (pendingApps == 0) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.APPROVAL,
        ),
        ProtectionItem(
            title = "Protección web",
            detail = if (webRunning) "Filtrando dominios peligrosos con una VPN local."
            else "Apagada. Bloquea phishing y sitios de malware. Funciona con tus cuentas puestas.",
            status = if (webRunning) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.WEB,
        ),
    )
}
