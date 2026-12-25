package com.apkguardian.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.background.BackgroundScheduler
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.realtime.RealtimeController
import com.apkguardian.core.web.RestoreDecision
import com.apkguardian.core.web.WebProtectionRestorer
import com.apkguardian.core.web.WebProtectionStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Tras reiniciar el teléfono o actualizar la app: reprograma la revisión, reactiva la vigilancia y la protección web
 * si estaban encendidas, y deja en el historial QUÉ pasó con cada una (para saber el motivo si algo no vuelve).
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val prefs = AppPreferences(appContext)
                if (prefs.periodicEnabled.first()) BackgroundScheduler.schedule(appContext)

                var watchNote = "apagada"
                if (prefs.realtimeWatch.first()) {
                    watchNote = if (RealtimeController.start(appContext)) "reactivada" else "Android no permitió iniciarla (se reintenta al abrir la app)"
                }

                val result = WebProtectionRestorer.restore(appContext)
                if (result.decision != RestoreDecision.NO_PEDIDA) {
                    WebProtectionStore(appContext).recordRestore(System.currentTimeMillis(), result.message)
                }

                val reason = if (action == Intent.ACTION_BOOT_COMPLETED) "El teléfono se reinició" else "APK Guardian se actualizó"
                SecurityEventLog(appContext).append(
                    listOf(
                        SecurityEvent(
                            System.currentTimeMillis(), SecurityEventType.REINICIO, "", "",
                            "$reason. Protección web: ${result.message} Vigilancia en tiempo real: $watchNote.",
                            if (result.decision == RestoreDecision.NO_PEDIDA || result.started) Importance.INFO else Importance.ATENCION,
                            false,
                        )
                    )
                )
                AppMonitor.sync(appContext, realtime = false)
            } catch (e: Exception) {
                // Se recupera todo al abrir la app.
            } finally {
                pending.finish()
            }
        }
    }
}
