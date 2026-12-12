package com.apkguardian.features.parental

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

data class LaunchableApp(val packageName: String, val label: String)

object LaunchableApps {

    /** Aplicaciones con icono en el menú, sin APK Guardian. */
    @Suppress("DEPRECATION")
    fun list(context: Context): List<LaunchableApp> {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved = try {
            if (Build.VERSION.SDK_INT >= 33) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0L))
            } else {
                pm.queryIntentActivities(intent, 0)
            }
        } catch (e: Exception) {
            emptyList()
        }
        return resolved
            .mapNotNull { info ->
                val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                val label = try { info.loadLabel(pm).toString() } catch (e: Exception) { pkg }
                LaunchableApp(pkg, label)
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
    }
}

private fun roleManager(context: Context): RoleManager? =
    context.getSystemService(Context.ROLE_SERVICE) as? RoleManager

/** true si APK Guardian es la pantalla de inicio del teléfono (dato real del sistema). */
fun isChildHomeActive(context: Context): Boolean = try {
    roleManager(context)?.isRoleHeld(RoleManager.ROLE_HOME) == true
} catch (e: Exception) {
    false
}

fun requestChildHomeIntent(context: Context): Intent? = try {
    val manager = roleManager(context)
    if (manager != null && manager.isRoleAvailable(RoleManager.ROLE_HOME)) {
        manager.createRequestRoleIntent(RoleManager.ROLE_HOME)
    } else null
} catch (e: Exception) {
    null
}
