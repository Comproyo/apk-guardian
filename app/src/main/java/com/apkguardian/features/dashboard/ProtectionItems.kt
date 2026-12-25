package com.apkguardian.features.dashboard

import android.content.Context
import android.os.Build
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

/** Solo se marca algo como ACTIVADA si se verifica de verdad. */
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
    val adminActive = dp.isAdminActive()
    val pinActive = auth.hasPin && auth.requireOnOpen
    val usb = SystemChecks.isUsbDebuggingEnabled(context)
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
            title = "Aprobación de apps nuevas",
            detail = if (pendingApps == 0) "Las apps nuevas quedan restringidas en el Modo infantil hasta que las apruebes."
            else "$pendingApps ${if (pendingApps == 1) "app nueva espera" else "apps nuevas esperan"} tu aprobación.",
            status = if (pendingApps == 0) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.APPROVAL,
        ),
        ProtectionItem(
            title = "Supervisión de instalaciones",
            detail = if (realtimeVerified) "Se revisa al abrir la app, cada hora y al instante de cada instalación."
            else "Se revisa al abrir la app y cada hora. Para avisos al instante, actívalos en Segundo plano y batería.",
            status = if (realtimeVerified) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.INSTALL_BLOCK,
        ),
        ProtectionItem(
            title = "Modo infantil",
            detail = if (childActive) "La pantalla de inicio muestra solo las apps permitidas."
            else "Elige las apps permitidas y actívalo. Funciona con tus cuentas puestas.",
            status = if (childActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.CHILD_MODE,
        ),
        ProtectionItem(
            title = "Protección web",
            detail = if (webRunning) "Filtrando dominios peligrosos con una VPN local."
            else "Apagada. Bloquea phishing, malware y anuncios. Funciona con tus cuentas puestas.",
            status = if (webRunning) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.WEB,
        ),
        ProtectionItem(
            title = "Protección contra desinstalación",
            detail = if (adminActive) "Para desinstalar APK Guardian hay que desactivar antes el administrador."
            else "Apagada. Actívala para que desinstalar la app exija un paso más.",
            status = if (adminActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            route = Routes.ADMIN,
            toggle = if (adminToggles != null) ToggleSpec(adminActive, adminToggles.uninstall) else null,
        ),
        ProtectionItem(
            title = "Protección USB y ADB",
            detail = when (usb) {
                true -> "La depuración USB está encendida. Apágala si no la usas."
                false -> "Apagada. Cualquier cambio queda registrado en el Historial."
                null -> "No se pudo leer el estado de la depuración USB."
            },
            status = when (usb) {
                true -> ProtectionStatus.DESACTIVADA
                false -> ProtectionStatus.ACTIVADA
                null -> ProtectionStatus.NO_VERIFICADA
            },
            route = Routes.USB_ADB,
        ),
        ProtectionItem(
            title = "Vigilancia en segundo plano",
            detail = backgroundState.detail,
            status = backgroundState.status,
            route = Routes.BACKGROUND,
        ),
    )
}
