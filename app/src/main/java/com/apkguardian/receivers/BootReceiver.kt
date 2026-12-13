package com.apkguardian.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.net.VpnService
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.background.BackgroundScheduler
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.web.WebProtectionService
import com.apkguardian.core.web.WebProtectionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tras reiniciar el teléfono o actualizar la app: reprograma la revisión, reactiva la protección web si
 * estaba encendida y deja constancia en el historial.
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                if (AppPreferences(appContext).periodicEnabled.first()) {
                    BackgroundScheduler.schedule(appContext)
                }

                // La VPN solo se reactiva si Android ya tiene el permiso concedido (no se muestra ninguna ventana).
                if (WebProtectionStore(appContext).wantsOn.first() && VpnService.prepare(appContext) == null) {
                    try {
                        appContext.startService(Intent(appContext, WebProtectionService::class.java))
                    } catch (e: Exception) {
                        // Android no permitió iniciarla ahora; se podrá encender desde la app.
                    }
                }

                if (action == Intent.ACTION_BOOT_COMPLETED) {
                    SecurityEventLog(appContext).append(
                        listOf(
                            SecurityEvent(
                                System.currentTimeMillis(), SecurityEventType.REINICIO, "", "",
                                "El teléfono se reinició y APK Guardian recuperó sus tareas.", Importance.INFO, false,
                            )
                        )
                    )
                }
                AppMonitor.sync(appContext, realtime = false)
            } catch (e: Exception) {
                // Se recupera todo al abrir la app.
            } finally {
                pending.finish()
            }
        }
    }
}
