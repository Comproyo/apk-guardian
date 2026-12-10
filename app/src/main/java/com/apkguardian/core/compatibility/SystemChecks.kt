package com.apkguardian.core.compatibility

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.PowerManager
import android.provider.Settings

/** Comprobaciones de solo lectura. No requieren permisos ni modifican el dispositivo. */
object SystemChecks {

    fun isDevicePolicyAvailable(context: Context): Boolean =
        context.packageManager.hasSystemFeature(PackageManager.FEATURE_DEVICE_ADMIN)

    fun isDeviceOwner(context: Context): Boolean {
        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as? DevicePolicyManager
            ?: return false
        return dpm.isDeviceOwnerApp(context.packageName)
    }

    /** null = el sistema no permitió leer el valor. */
    fun isUsbDebuggingEnabled(context: Context): Boolean? = readGlobalFlag(context, Settings.Global.ADB_ENABLED)

    fun isDeveloperOptionsEnabled(context: Context): Boolean? =
        readGlobalFlag(context, Settings.Global.DEVELOPMENT_SETTINGS_ENABLED)

    fun isIgnoringBatteryOptimizations(context: Context): Boolean? {
        val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    private val manufacturersWithAggressiveBattery = setOf(
        "xiaomi", "redmi", "poco", "huawei", "honor", "oppo", "realme", "oneplus", "vivo", "samsung"
    )

    fun manufacturerMayLimitBackground(manufacturer: String): Boolean =
        manufacturer.lowercase() in manufacturersWithAggressiveBattery

    private fun readGlobalFlag(context: Context, key: String): Boolean? = try {
        Settings.Global.getInt(context.contentResolver, key, 0) == 1
    } catch (e: Exception) {
        null
    }
}
