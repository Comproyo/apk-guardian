package com.apkguardian.core.admin

import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.apkguardian.admin.AdminReceiver

/**
 * Administrador de dispositivo básico. Mientras esté activo, Android obliga a desactivarlo antes de
 * desinstalar la app. Es un obstáculo, no un bloqueo, y no da ningún otro privilegio.
 */
class DevicePolicyController(context: Context) {
    private val appContext = context.applicationContext
    private val dpm = appContext.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager

    val admin: ComponentName = ComponentName(appContext, AdminReceiver::class.java)

    fun isAdminActive(): Boolean = try {
        dpm.isAdminActive(admin)
    } catch (e: Exception) {
        false
    }

    /** Intent oficial para que el usuario active el administrador. */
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
}
