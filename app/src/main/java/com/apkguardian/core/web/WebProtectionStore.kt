package com.apkguardian.core.web

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.webStore by preferencesDataStore(name = "guardian_web")

data class RestoreRecord(val timeMillis: Long, val message: String)

data class SourceInfo(val updatedMillis: Long?, val count: Int?)

data class WebSnapshot(
    val userBlocked: Set<String>,
    val userAllowed: Set<String>,
    val enabledSources: Set<String>,
)

/** Preferencias de la protección web: listas del usuario, fuentes activas y estado de las descargas. */
class WebProtectionStore(context: Context) {
    private val store = context.applicationContext.webStore

    private val userBlockedKey = stringSetPreferencesKey("user_blocked")
    private val userAllowedKey = stringSetPreferencesKey("user_allowed")
    private val enabledSourcesKey = stringSetPreferencesKey("enabled_sources")
    private val pauseUntilKey = longPreferencesKey("pause_until")
    private val pauseAllowedKey = stringSetPreferencesKey("pause_allowed")
    private val wantsOnKey = booleanPreferencesKey("wants_on")

    private val data = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    private fun defaultSources(): Set<String> = ListSource.values().map { it.id }.toSet()

    val userBlocked: Flow<Set<String>> = data.map { it[userBlockedKey] ?: emptySet() }
    val userAllowed: Flow<Set<String>> = data.map { it[userAllowedKey] ?: emptySet() }
    val enabledSources: Flow<Set<String>> = data.map { it[enabledSourcesKey] ?: defaultSources() }

    /** Hasta cuándo dura la pausa manual de internet (0 = no hay pausa). */
    val pauseUntil: Flow<Long> = data.map { it[pauseUntilKey] ?: 0L }

    /** Dominios que siguen funcionando mientras internet está en pausa. */
    val pauseAllowed: Flow<Set<String>> = data.map { it[pauseAllowedKey] ?: emptySet() }

    /** Lo que el usuario dejó pedido (para recuperarlo después de reiniciar en la Etapa 7). */
    val wantsOn: Flow<Boolean> = data.map { it[wantsOnKey] ?: false }

    fun sourceInfo(id: String): Flow<SourceInfo> = data.map {
        SourceInfo(it[longPreferencesKey("updated_$id")], it[intPreferencesKey("count_$id")])
    }

    /** Resultado del último intento de reactivar la protección tras reiniciar o al abrir la app. */
    val lastRestore: Flow<RestoreRecord?> = data.map {
        val time = it[longPreferencesKey("restore_time")]
        val message = it[stringPreferencesKey("restore_msg")]
        if (time != null && message != null) RestoreRecord(time, message) else null
    }

    suspend fun recordRestore(timeMillis: Long, message: String) {
        store.edit {
            it[longPreferencesKey("restore_time")] = timeMillis
            it[stringPreferencesKey("restore_msg")] = message
        }
    }

    suspend fun snapshot(): WebSnapshot {
        val p = data.first()
        return WebSnapshot(
            userBlocked = p[userBlockedKey] ?: emptySet(),
            userAllowed = p[userAllowedKey] ?: emptySet(),
            enabledSources = p[enabledSourcesKey] ?: defaultSources(),
        )
    }

    suspend fun addUserDomain(blocked: Boolean, domain: String) {
        val key = if (blocked) userBlockedKey else userAllowedKey
        store.edit { p -> p[key] = (p[key] ?: emptySet()) + domain }
    }

    suspend fun removeUserDomain(blocked: Boolean, domain: String) {
        val key = if (blocked) userBlockedKey else userAllowedKey
        store.edit { p -> p[key] = (p[key] ?: emptySet()) - domain }
    }

    suspend fun replaceUserLists(blocked: Set<String>, allowed: Set<String>) {
        store.edit { p ->
            p[userBlockedKey] = blocked
            p[userAllowedKey] = allowed
        }
    }

    suspend fun setEnabledSources(ids: Set<String>) {
        store.edit { p -> p[enabledSourcesKey] = ids }
    }

    suspend fun setSourceEnabled(id: String, enabled: Boolean) {
        store.edit { p ->
            val current = p[enabledSourcesKey] ?: defaultSources()
            p[enabledSourcesKey] = if (enabled) current + id else current - id
        }
    }

    suspend fun recordUpdate(id: String, count: Int) {
        store.edit { p ->
            p[longPreferencesKey("updated_$id")] = System.currentTimeMillis()
            p[intPreferencesKey("count_$id")] = count
        }
    }

    suspend fun setPauseUntil(millis: Long) {
        store.edit { it[pauseUntilKey] = millis }
    }

    suspend fun addPauseAllowed(domain: String) {
        store.edit { p -> p[pauseAllowedKey] = (p[pauseAllowedKey] ?: emptySet()) + domain }
    }

    suspend fun removePauseAllowed(domain: String) {
        store.edit { p -> p[pauseAllowedKey] = (p[pauseAllowedKey] ?: emptySet()) - domain }
    }

    suspend fun setWantsOn(value: Boolean) {
        store.edit { it[wantsOnKey] = value }
    }
}
