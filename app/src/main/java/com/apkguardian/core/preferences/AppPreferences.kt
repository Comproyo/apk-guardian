package com.apkguardian.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore by preferencesDataStore(name = "guardian_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }

class AppPreferences(context: Context) {
    private val store = context.applicationContext.dataStore

    private object Keys {
        val SETUP_DONE = booleanPreferencesKey("setup_done")
        val THEME = stringPreferencesKey("theme_mode")
        val PERIODIC = booleanPreferencesKey("periodic_check")
        val NOTIFICATIONS = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_NEW_APPS = booleanPreferencesKey("notify_new_apps")
        val LOCK_TIMEOUT = longPreferencesKey("lock_timeout_ms")
        val REALTIME_WATCH = booleanPreferencesKey("realtime_watch")
    }

    private val safeData = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val setupDone: Flow<Boolean> = safeData.map { it[Keys.SETUP_DONE] ?: false }

    val themeMode: Flow<ThemeMode> = safeData.map { prefs ->
        prefs[Keys.THEME]?.let { name -> ThemeMode.values().firstOrNull { it.name == name } }
            ?: ThemeMode.SYSTEM
    }

    /** Revisión periódica en segundo plano. Encendida por defecto. */
    val periodicEnabled: Flow<Boolean> = safeData.map { it[Keys.PERIODIC] ?: true }

    /** Avisos de seguridad. Apagados por defecto hasta que el usuario los active. */
    val notificationsEnabled: Flow<Boolean> = safeData.map { it[Keys.NOTIFICATIONS] ?: false }

    /** Avisar de cada aplicación nueva (para aprobarla). Apagado por defecto. */
    val notifyNewApps: Flow<Boolean> = safeData.map { it[Keys.NOTIFY_NEW_APPS] ?: false }

    /** Tiempo fuera de la app tras el cual se vuelve a pedir el PIN (0 = al instante). */
    val lockTimeoutMs: Flow<Long> = safeData.map { it[Keys.LOCK_TIMEOUT] ?: 30_000L }

    /** Servicio de vigilancia en tiempo real (notificación fija). Apagado por defecto. */
    val realtimeWatch: Flow<Boolean> = safeData.map { it[Keys.REALTIME_WATCH] ?: false }

    suspend fun setRealtimeWatch(value: Boolean) {
        store.edit { it[Keys.REALTIME_WATCH] = value }
    }

    suspend fun setNotifyNewApps(value: Boolean) {
        store.edit { it[Keys.NOTIFY_NEW_APPS] = value }
    }

    suspend fun setLockTimeoutMs(value: Long) {
        store.edit { it[Keys.LOCK_TIMEOUT] = value }
    }

    suspend fun setPeriodicEnabled(value: Boolean) {
        store.edit { it[Keys.PERIODIC] = value }
    }

    suspend fun setNotificationsEnabled(value: Boolean) {
        store.edit { it[Keys.NOTIFICATIONS] = value }
    }

    suspend fun setSetupDone(value: Boolean) {
        store.edit { it[Keys.SETUP_DONE] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME] = mode.name }
    }
}
