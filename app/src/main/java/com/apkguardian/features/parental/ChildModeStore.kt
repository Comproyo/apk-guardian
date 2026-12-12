package com.apkguardian.features.parental

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.childStore by preferencesDataStore(name = "guardian_child")

/** Aplicaciones que el propietario permite ver en la pantalla infantil. El resto queda restringido. */
class ChildModeStore(context: Context) {
    private val store = context.applicationContext.childStore
    private val allowedKey = stringSetPreferencesKey("allowed")

    val allowed: Flow<Set<String>> = store.data
        .catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
        .map { it[allowedKey] ?: emptySet() }

    suspend fun setAllowed(packageName: String, allowed: Boolean) {
        store.edit { p ->
            val current = p[allowedKey] ?: emptySet()
            p[allowedKey] = if (allowed) current + packageName else current - packageName
        }
    }

    suspend fun setAll(packages: Set<String>) {
        store.edit { it[allowedKey] = packages }
    }
}
