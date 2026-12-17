package com.apkguardian.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.preferences.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Recibe los avisos del sistema cuando se instala, actualiza o elimina una aplicación.
 * Android no garantiza entregarlos con la app cerrada en todos los fabricantes; por eso
 * la app también compara con la última revisión cada vez que se abre.
 */
class PackageEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_PACKAGE_ADDED &&
            action != Intent.ACTION_PACKAGE_REMOVED &&
            action != Intent.ACTION_PACKAGE_REPLACED
        ) return
        if (intent.data?.schemeSpecificPart == context.packageName) return

        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val events = AppMonitor.syncEvents(appContext, realtime = true)
                // Aviso inmediato de la instalación, si el usuario activó los avisos.
                val prefs = AppPreferences(appContext)
                if (prefs.notificationsEnabled.first()) {
                    Notifier.notifyAlerts(appContext, events, prefs.notifyNewApps.first())
                }
            } finally {
                pending.finish()
            }
        }
    }
}
