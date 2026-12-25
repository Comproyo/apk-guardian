package com.apkguardian.workers

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.compatibility.SettingsMonitor
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.web.RestoreDecision
import com.apkguardian.core.web.WebProtectionRestorer
import com.apkguardian.core.web.WebProtectionStore
import kotlinx.coroutines.flow.first

/**
 * Revisión periódica: aplicaciones nuevas, depuración USB y administrador. Solo lee y registra; no usa red.
 * Si algo falla, termina sin reintentar para no gastar batería.
 */
class SecurityCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val context = applicationContext
        try {
            val found = mutableListOf<SecurityEvent>()
            found += AppMonitor.syncEvents(context, realtime = false)
            SettingsMonitor.check(context)?.let { found += it }
            SettingsMonitor.checkAdmin(context)?.let { found += it }

            // Si la protección web debería estar encendida y no lo está, se intenta recuperarla.
            val restore = WebProtectionRestorer.restore(context)
            if (restore.decision == RestoreDecision.INTENTAR || restore.decision == RestoreDecision.FALTA_PERMISO) {
                WebProtectionStore(context).recordRestore(System.currentTimeMillis(), "Revisión periódica: protección web ${restore.message}")
            }

            SecurityEventLog(context).markBackgroundRun(System.currentTimeMillis())

            val prefs = AppPreferences(context)
            if (prefs.notificationsEnabled.first()) {
                Notifier.notifyAlerts(context, found, prefs.notifyNewApps.first())
            }
        } catch (e: Exception) {
            // Se vuelve a intentar en la próxima revisión programada.
        }
        return Result.success()
    }
}
