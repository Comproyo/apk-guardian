package com.apkguardian.core.compatibility

import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.UserManager
import com.apkguardian.core.admin.AdminRestrictions
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.background.BackgroundStatus
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.web.WebProtectionState
import com.apkguardian.features.parental.isChildHomeActive
import kotlinx.coroutines.flow.first

data class DiagnosticsResult(
    val appVersion: String,
    val device: List<Pair<String, String>>,
    val items: List<DiagnosticItem>,
)

/** Lee el estado real del teléfono. Cada función recibe uno de los estados oficiales del proyecto. */
object DiagnosticsCollector {

    @Suppress("DEPRECATION")
    private fun hasPackage(pm: PackageManager, name: String): Boolean = try {
        pm.getPackageInfo(name, 0)
        true
    } catch (e: Exception) {
        false
    }

    @Suppress("DEPRECATION")
    private fun versionOf(context: Context): String = try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida"
    } catch (e: Exception) {
        "desconocida"
    }

    /** Huella abreviada de la firma de la app. Si cambia entre versiones, Android no deja instalar encima. */
    private fun signatureOf(context: Context): String {
        val fingerprint = AppScanner.installedCerts(context, context.packageName)?.firstOrNull()
            ?: return "No disponible"
        return fingerprint.take(29) + "…"
    }

    suspend fun collect(context: Context): DiagnosticsResult {
        val pm = context.packageManager
        val dp = DevicePolicyController(context)
        val info = DeviceInfo.read()
        val owner = dp.isDeviceOwner()
        val aggressive = SystemChecks.manufacturerMayLimitBackground(info.manufacturer)
        val ignoring = SystemChecks.isIgnoringBatteryOptimizations(context)
        val usb = SystemChecks.isUsbDebuggingEnabled(context)
        val dev = SystemChecks.isDeveloperOptionsEnabled(context)
        val auth = AuthRepository(context).state.first()
        val prefs = AppPreferences(context)
        val log = SecurityEventLog(context)

        val device = listOf(
            "Fabricante" to info.manufacturer,
            "Marca" to Build.BRAND.orEmpty(),
            "Modelo" to info.model,
            "Versión de Android" to info.androidRelease,
            "Nivel de API" to info.apiLevel.toString(),
            "Parche de seguridad" to (Build.VERSION.SECURITY_PATCH ?: "desconocido"),
            "Opciones de desarrollador" to when (dev) { true -> "Habilitadas"; false -> "Deshabilitadas"; null -> "No accesible" },
            "Firma de APK Guardian (SHA-256)" to signatureOf(context),
        )

        val items = mutableListOf<DiagnosticItem>()
        fun add(name: String, status: ProtectionStatus, detail: String) {
            items += DiagnosticItem(name, status, detail)
        }

        add(
            "Versión de Android compatible",
            if (info.isSupported) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_DISPONIBLE,
            if (info.isSupported) "Android 10 o superior." else "Se requiere Android 10 o superior.",
        )
        add(
            "Administración de dispositivos (DevicePolicyManager)",
            if (SystemChecks.isDevicePolicyAvailable(context)) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_DISPONIBLE,
            if (SystemChecks.isDevicePolicyAvailable(context)) "Este teléfono la ofrece." else "Este teléfono no la ofrece.",
        )
        add(
            "Device Owner",
            if (owner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            if (owner) "APK Guardian es propietario del dispositivo." else "No está activo. Los bloqueos reales lo necesitan.",
        )
        add(
            "Administrador de dispositivo básico",
            if (dp.isAdminActive()) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            if (dp.isAdminActive()) "Activo: hay que desactivarlo antes de desinstalar." else "Apagado.",
        )

        if (owner) {
            val active = AdminRestrictions.all.count { dp.hasRestriction(it.key) }
            add(
                "Restricciones del sistema",
                if (active > 0) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
                "$active de ${AdminRestrictions.all.size} bloqueos activos.",
            )
        } else {
            add("Restricciones del sistema", ProtectionStatus.REQUIERE_DEVICE_OWNER, "Solo se pueden aplicar con Device Owner.")
        }

        val visible = try { pm.getInstalledPackages(0).size } catch (e: Exception) { 0 }
        add(
            "Permiso para ver las apps instaladas",
            if (visible >= 20) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_VERIFICADA,
            if (visible >= 20) "Se ven $visible aplicaciones." else "Solo se ven $visible aplicaciones; el sistema podría estar limitando la lista.",
        )
        add(
            "Fuentes desconocidas",
            ProtectionStatus.NO_VERIFICADA,
            "Android solo informa de este permiso app por app. Revisa «Supervisión de instalaciones».",
        )
        add(
            "Depuración USB",
            when {
                usb == null -> ProtectionStatus.NO_VERIFICADA
                usb == true -> ProtectionStatus.DESACTIVADA
                else -> ProtectionStatus.ACTIVADA
            },
            when (usb) { true -> "Encendida: permite instalar desde una computadora."; false -> "Apagada."; null -> "No accesible." },
        )
        add(
            "Protección web",
            if (WebProtectionState.running.value) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            if (WebProtectionState.running.value) "La VPN local está filtrando dominios." else "Apagada.",
        )
        add(
            "Modo infantil",
            if (isChildHomeActive(context)) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            if (isChildHomeActive(context)) "Es la pantalla de inicio del teléfono." else "No es la pantalla de inicio.",
        )
        add(
            "PIN de administrador",
            if (auth.hasPin && auth.requireOnOpen) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA,
            when {
                !auth.hasPin -> "Sin PIN."
                auth.requireOnOpen -> "Se pide al abrir la app."
                else -> "Guardado, pero no se pide al abrir."
            },
        )

        val background = BackgroundStatus.evaluate(
            enabled = prefs.periodicEnabled.first(),
            lastRunMillis = log.lastBackgroundRun.first(),
            nowMillis = System.currentTimeMillis(),
            aggressiveManufacturer = aggressive,
            ignoringBatteryOptimizations = ignoring,
        )
        add("Revisión en segundo plano", background.status, background.detail)

        add(
            "Optimización de batería",
            when {
                ignoring == true -> ProtectionStatus.ACTIVADA
                ignoring == false && aggressive -> ProtectionStatus.LIMITADA_FABRICANTE
                else -> ProtectionStatus.NO_VERIFICADA
            },
            when {
                ignoring == true -> "La app no está limitada por la batería."
                ignoring == false && aggressive -> "Tu fabricante suele limitar apps en segundo plano. Sigue la guía de batería."
                ignoring == false -> "Optimizada por el sistema."
                else -> "No accesible."
            },
        )
        add(
            "Avisos de seguridad",
            when {
                Notifier.canNotify(context) && prefs.notificationsEnabled.first() -> ProtectionStatus.ACTIVADA
                Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(context) -> ProtectionStatus.REQUIERE_AUTORIZACION
                else -> ProtectionStatus.DESACTIVADA
            },
            if (prefs.notificationsEnabled.first()) "Activados." else "Apagados (se activan en Segundo plano y batería).",
        )

        val google = hasPackage(pm, "com.google.android.gms")
        val huawei = hasPackage(pm, "com.huawei.hwid")
        add(
            "Servicios de Google",
            if (google) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_DISPONIBLE,
            when {
                google -> "Disponibles (APK Guardian no los necesita)."
                huawei -> "No hay servicios de Google; hay servicios de Huawei. APK Guardian funciona igual."
                else -> "No disponibles. APK Guardian funciona igual."
            },
        )

        return DiagnosticsResult(versionOf(context), device, items)
    }
}
