package com.apkguardian.core.backup

import android.content.Context
import android.content.Intent
import com.apkguardian.core.background.BackgroundScheduler
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.core.web.WebProtectionService
import com.apkguardian.core.web.WebProtectionState
import com.apkguardian.core.web.WebProtectionStore
import com.apkguardian.features.parental.ChildModeStore
import kotlinx.coroutines.flow.first

object BackupRepository {

    suspend fun collect(context: Context): BackupData {
        val prefs = AppPreferences(context)
        val web = WebProtectionStore(context).snapshot()
        return BackupData(
            theme = prefs.themeMode.first().name,
            periodic = prefs.periodicEnabled.first(),
            notifications = prefs.notificationsEnabled.first(),
            childAllowed = ChildModeStore(context).allowed.first(),
            webBlocked = web.userBlocked,
            webAllowed = web.userAllowed,
            webSources = web.enabledSources,
        )
    }

    /** Aplica una copia ya validada. El PIN y las claves no se tocan. */
    suspend fun apply(context: Context, data: BackupData) {
        val prefs = AppPreferences(context)
        prefs.setThemeMode(ThemeMode.values().firstOrNull { it.name == data.theme } ?: ThemeMode.SYSTEM)

        prefs.setPeriodicEnabled(data.periodic)
        if (data.periodic) BackgroundScheduler.schedule(context) else BackgroundScheduler.cancel(context)

        // Los avisos solo se activan si Android ya permite mostrarlos.
        prefs.setNotificationsEnabled(data.notifications && Notifier.canNotify(context))

        ChildModeStore(context).setAll(data.childAllowed)

        val web = WebProtectionStore(context)
        web.replaceUserLists(data.webBlocked, data.webAllowed)
        web.setEnabledSources(data.webSources)
        if (WebProtectionState.running.value) {
            try {
                context.startService(
                    Intent(context, WebProtectionService::class.java).setAction(WebProtectionService.ACTION_RELOAD)
                )
            } catch (e: Exception) {
                // Se recargan las listas la próxima vez que se encienda la protección.
            }
        }
    }
}
