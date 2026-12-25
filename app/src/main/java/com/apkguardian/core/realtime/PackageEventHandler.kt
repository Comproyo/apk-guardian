package com.apkguardian.core.realtime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.preferences.AppPreferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Procesa el aviso del sistema de «app instalada, actualizada o eliminada». */
object PackageEventHandler {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    fun handle(context: Context, intent: Intent, pending: BroadcastReceiver.PendingResult?) {
        val action = intent.action
        val relevant = action == Intent.ACTION_PACKAGE_ADDED ||
            action == Intent.ACTION_PACKAGE_REMOVED ||
            action == Intent.ACTION_PACKAGE_REPLACED
        if (!relevant || intent.data?.schemeSpecificPart == context.packageName) {
            pending?.finish()
            return
        }
        val appContext = context.applicationContext
        scope.launch {
            try {
                val events = AppMonitor.syncEvents(appContext, realtime = true)
                val prefs = AppPreferences(appContext)
                if (prefs.notificationsEnabled.first()) {
                    Notifier.notifyAlerts(appContext, events, prefs.notifyNewApps.first())
                }
            } catch (e: Exception) {
                // Se recupera en la próxima revisión.
            } finally {
                pending?.finish()
            }
        }
    }
}
