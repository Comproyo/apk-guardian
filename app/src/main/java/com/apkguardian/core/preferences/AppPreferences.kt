package com.apkguardian.core.preferences

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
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
    }

    private val safeData = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val setupDone: Flow<Boolean> = safeData.map { it[Keys.SETUP_DONE] ?: false }

    val themeMode: Flow<ThemeMode> = safeData.map { prefs ->
        prefs[Keys.THEME]?.let { name -> ThemeMode.values().firstOrNull { it.name == name } }
            ?: ThemeMode.SYSTEM
    }

    suspend fun setSetupDone(value: Boolean) {
        store.edit { it[Keys.SETUP_DONE] = value }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        store.edit { it[Keys.THEME] = mode.name }
    }
}
