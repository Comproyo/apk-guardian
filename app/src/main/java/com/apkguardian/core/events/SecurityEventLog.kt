package com.apkguardian.core.events

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.securityStore by preferencesDataStore(name = "guardian_security")

enum class Importance(val label: String) { INFO("Informativa"), ATENCION("Atención"), ALTA("Alta") }

enum class SecurityEventType(val label: String) {
    APP_NUEVA("Aplicación nueva detectada"),
    APP_ACTUALIZADA("Aplicación actualizada"),
    APP_ELIMINADA("Aplicación eliminada"),
    BASE_INICIAL("Primer registro de aplicaciones"),
    ADMIN_ACTIVADO("Administrador de dispositivo activado"),
    ADMIN_DESACTIVACION_SOLICITADA("Intento de desactivar el administrador"),
    ADMIN_DESACTIVADO("Administrador de dispositivo desactivado"),
    RESTRICCION_CAMBIADA("Restricción del sistema modificada"),
    USB_DEPURACION_ACTIVADA("Depuración USB activada"),
    USB_DEPURACION_DESACTIVADA("Depuración USB desactivada"),
    SITIO_BLOQUEADO("Sitio peligroso bloqueado"),
    REINICIO("Teléfono reiniciado"),
}

data class SecurityEvent(
    val timeMillis: Long,
    val type: SecurityEventType,
    val packageName: String,
    val appLabel: String,
    val detail: String,
    val importance: Importance,
    val realtime: Boolean,
)

private object Keys {
    val events = stringPreferencesKey("events")
    val snapshot = stringPreferencesKey("snapshot")
    val lastRealtime = longPreferencesKey("last_realtime")
    val lastAdb = intPreferencesKey("last_adb")
    val lastAdbChange = longPreferencesKey("last_adb_change")
    val lastAdmin = intPreferencesKey("last_admin")
    val lastBackground = longPreferencesKey("last_background")
}

private const val MAX_EVENTS = 200

/**
 * Registro local (últimos 200 eventos) y copia de las apps de usuario conocidas.
 * En la Etapa 6 se migrará a Room con filtros, búsqueda y exportación.
 */
class SecurityEventLog(context: Context) {
    private val store = context.applicationContext.securityStore

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val events: Flow<List<SecurityEvent>> = data.map { parse(it[Keys.events].orEmpty()) }

    /** Momento del último aviso real recibido del sistema (verifica que el receptor funciona). */
    val lastRealtime: Flow<Long?> = data.map { it[Keys.lastRealtime] }

    suspend fun append(newEvents: List<SecurityEvent>) {
        if (newEvents.isEmpty()) return
        store.edit { p ->
            val lines = p[Keys.events].orEmpty().lines().filter { it.isNotBlank() }
            p[Keys.events] = (lines + newEvents.map(::encode)).takeLast(MAX_EVENTS).joinToString("\n")
        }
    }

    /** Momento del último cambio de la depuración USB que se detectó. */
    val adbChange: Flow<Long?> = data.map { it[Keys.lastAdbChange] }

    suspend fun readLastAdb(): Boolean? = store.data.first()[Keys.lastAdb]?.let { it == 1 }

    suspend fun writeLastAdb(value: Boolean, changeTime: Long?) {
        store.edit { p ->
            p[Keys.lastAdb] = if (value) 1 else 0
            if (changeTime != null) p[Keys.lastAdbChange] = changeTime
        }
    }

    /** Borra los eventos de aplicaciones y administración. El registro de acceso se guarda aparte y no se borra. */
    suspend fun clearEvents() {
        store.edit { it.remove(Keys.events) }
    }

    /** Última vez que se ejecutó la revisión en segundo plano. */
    val lastBackgroundRun: Flow<Long?> = data.map { it[Keys.lastBackground] }

    suspend fun markBackgroundRun(timeMillis: Long) {
        store.edit { it[Keys.lastBackground] = timeMillis }
    }

    suspend fun readLastAdmin(): Boolean? = store.data.first()[Keys.lastAdmin]?.let { it == 1 }

    suspend fun writeLastAdmin(active: Boolean) {
        store.edit { it[Keys.lastAdmin] = if (active) 1 else 0 }
    }

    suspend fun markRealtime(timeMillis: Long) {
        store.edit { it[Keys.lastRealtime] = timeMillis }
    }

    /** null si todavía no existe una primera revisión. */
    suspend fun readSnapshot(): Map<String, Pair<Long, String>>? {
        val raw = store.data.first()[Keys.snapshot] ?: return null
        val map = LinkedHashMap<String, Pair<Long, String>>()
        raw.lines().forEach { line ->
            val parts = line.split("|", limit = 3)
            if (parts.size == 3) {
                val time = parts[1].toLongOrNull() ?: return@forEach
                map[parts[0]] = time to parts[2]
            }
        }
        return map
    }

    suspend fun writeSnapshot(snapshot: Map<String, Pair<Long, String>>) {
        store.edit { p ->
            p[Keys.snapshot] = snapshot.entries.joinToString("\n") { (pkg, value) ->
                "$pkg|${value.first}|${clean(value.second)}"
            }
        }
    }

    private fun clean(text: String): String = text.replace('|', ' ').replace('\n', ' ').replace('\r', ' ')

    private fun encode(e: SecurityEvent): String = listOf(
        e.timeMillis.toString(), e.type.name, clean(e.packageName), clean(e.appLabel),
        clean(e.detail), e.importance.name, if (e.realtime) "1" else "0",
    ).joinToString("|")

    private fun parse(raw: String): List<SecurityEvent> =
        raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size != 7) return@mapNotNull null
            val time = p[0].toLongOrNull() ?: return@mapNotNull null
            val type = SecurityEventType.values().firstOrNull { it.name == p[1] } ?: return@mapNotNull null
            val importance = Importance.values().firstOrNull { it.name == p[5] } ?: Importance.INFO
            SecurityEvent(time, type, p[2], p[3], p[4], importance, p[6] == "1")
        }.reversed()
}
