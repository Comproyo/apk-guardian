package com.apkguardian.core.admin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.UserManager
import com.apkguardian.admin.AdminReceiver

data class RestrictionSpec(
    val key: String,
    val title: String,
    val detail: String,
    val warning: String,
)

object AdminRestrictions {
    val all: List<RestrictionSpec> = listOf(
        RestrictionSpec(
            UserManager.DISALLOW_INSTALL_APPS,
            "Bloquear todas las instalaciones",
            "Nadie puede instalar aplicaciones, ni desde Google Play ni desde archivos.",
            "También bloquea las actualizaciones de APK Guardian. Para actualizarla, desactiva este bloqueo con tu PIN y vuelve a activarlo después.",
        ),
        RestrictionSpec(
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
            "Bloquear instalación desde archivos (usuario)",
            "Impide instalar APK desde navegadores, WhatsApp, Telegram o gestores de archivos. Google Play sigue funcionando.",
            "Impide instalar APK descargados, incluida una actualización manual de APK Guardian. Desactívalo con tu PIN para actualizar.",
        ),
        RestrictionSpec(
            UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY,
            "Bloquear instalación desde archivos (global)",
            "Igual que el anterior, pero también para otros perfiles y usuarios del teléfono.",
            "Impide instalar APK descargados en todo el teléfono. Desactívalo con tu PIN para actualizar APK Guardian.",
        ),
        RestrictionSpec(
            UserManager.DISALLOW_UNINSTALL_APPS,
            "Bloquear desinstalaciones",
            "Nadie puede desinstalar ninguna aplicación.",
            "Tampoco podrás desinstalar tus propias apps hasta desactivarlo con tu PIN.",
        ),
        RestrictionSpec(
            UserManager.DISALLOW_DEBUGGING_FEATURES,
            "Bloquear la depuración USB",
            "Impide activar la depuración USB, así nadie puede instalar o controlar el teléfono desde una computadora.",
            "Mientras esté activo no podrás usar ADB, ni siquiera el asistente de Device Owner. Desactívalo con tu PIN cuando lo necesites.",
        ),
        RestrictionSpec(
            UserManager.DISALLOW_APPS_CONTROL,
            "Bloquear forzar detención y borrar datos",
            "Impide detener apps o borrar sus datos desde Ajustes, incluida APK Guardian.",
            "Ajustes mostrará esas opciones deshabilitadas para todas las aplicaciones.",
        ),
    )
}

/**
 * Único punto que habla con DevicePolicyManager. Cada función comprueba el estado real
 * y devuelve false si Android no permite la operación; nunca finge que algo quedó activo.
 */
class DevicePolicyController(context: Context) {
    private val appContext = context.applicationContext
    private val dpm = appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
    private val userManager = appContext.getSystemService(Context.USER_SERVICE) as UserManager
    private val packageName = appContext.packageName

    val admin: ComponentName = ComponentName(appContext, AdminReceiver::class.java)

    fun isDeviceOwner(): Boolean = try {
        dpm.isDeviceOwnerApp(packageName)
    } catch (e: Exception) {
        false
    }

    fun isAdminActive(): Boolean = try {
        dpm.isAdminActive(admin)
    } catch (e: Exception) {
        false
    }

    fun hasRestriction(key: String): Boolean = try {
        userManager.hasUserRestriction(key)
    } catch (e: Exception) {
        false
    }

    /** true solo si, tras el cambio, el sistema confirma el estado pedido. */
    fun setRestriction(key: String, enabled: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        return try {
            if (enabled) dpm.addUserRestriction(admin, key) else dpm.clearUserRestriction(admin, key)
            hasRestriction(key) == enabled
        } catch (e: SecurityException) {
            false
        }
    }

    fun isUninstallProtected(): Boolean {
        if (!isDeviceOwner()) return false
        return try {
            dpm.isUninstallBlocked(admin, packageName)
        } catch (e: Exception) {
            false
        }
    }

    fun setUninstallProtected(enabled: Boolean): Boolean {
        if (!isDeviceOwner()) return false
        return try {
            dpm.setUninstallBlocked(admin, packageName, enabled)
            isUninstallProtected() == enabled
        } catch (e: SecurityException) {
            false
        }
    }

    /** Intent oficial para que el usuario active el administrador básico. */
    fun addAdminIntent(): Intent =
        Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
            .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)
            .putExtra(
                DevicePolicyManager.EXTRA_ADD_EXPLANATION,
                "Con APK Guardian como administrador, para desinstalarla hay que desactivar antes este permiso en Ajustes. " +
                    "No permite borrar datos ni bloquear el teléfono.",
            )

    fun removeAdmin(): Boolean = try {
        dpm.removeActiveAdmin(admin)
        !isAdminActive()
    } catch (e: Exception) {
        false
    }

    /**
     * Devuelve el control del teléfono: quita los bloqueos que puso APK Guardian y renuncia a ser Device Owner.
     * Android solo permite hacerlo desde la propia app; no hay otra salida sin restablecer.
     */
    @Suppress("DEPRECATION")
    fun releaseOwnership(): Boolean {
        if (!isDeviceOwner()) return false
        return try {
            AdminRestrictions.all.forEach { spec ->
                try { dpm.clearUserRestriction(admin, spec.key) } catch (e: Exception) { }
            }
            try { dpm.setUninstallBlocked(admin, packageName, false) } catch (e: Exception) { }
            dpm.clearDeviceOwnerApp(packageName)
            !isDeviceOwner()
        } catch (e: Exception) {
            false
        }
    }
}
