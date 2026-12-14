package com.apkguardian.core.events

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.apkguardian.core.database.GuardianDatabase
import com.apkguardian.core.database.SecurityEventEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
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
    val legacyEvents = stringPreferencesKey("events")
    val eventsMigrated = booleanPreferencesKey("events_migrated_to_room")
    val snapshot = stringPreferencesKey("snapshot")
    val lastRealtime = longPreferencesKey("last_realtime")
    val lastAdb = intPreferencesKey("last_adb")
    val lastAdbChange = longPreferencesKey("last_adb_change")
    val lastAdmin = intPreferencesKey("last_admin")
    val lastBackground = longPreferencesKey("last_background")
}

private const val MAX_EVENTS = 1000
private val migrationLock = Mutex()

/**
 * Historial de seguridad. Los eventos viven en Room (hasta 1000); los datos pequeños de estado
 * (última revisión, copia de apps conocidas…) siguen en DataStore.
 * Al primer uso, los eventos antiguos guardados en DataStore pasan a Room sin perderse.
 */
class SecurityEventLog(context: Context) {
    private val appContext = context.applicationContext
    private val store = appContext.securityStore

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    private fun dao() = GuardianDatabase.get(appContext).events()

    val events: Flow<List<SecurityEvent>> = flow {
        ensureMigrated()
        emitAll(dao().observe(MAX_EVENTS).map { rows -> rows.mapNotNull { it.toModel() } })
    }

    suspend fun append(newEvents: List<SecurityEvent>) {
        if (newEvents.isEmpty()) return
        ensureMigrated()
        dao().insertAll(newEvents.map { it.toEntity() })
        dao().trim(MAX_EVENTS)
    }

    /** Borra los eventos de aplicaciones, administración, USB y web. El registro de acceso se guarda aparte y no se borra. */
    suspend fun clearEvents() {
        ensureMigrated()
        dao().clear()
    }

    private suspend fun ensureMigrated() {
        migrationLock.withLock {
            val prefs = store.data.first()
            if (prefs[Keys.eventsMigrated] == true) return
            val legacy = parseLegacy(prefs[Keys.legacyEvents].orEmpty())
            if (legacy.isNotEmpty()) dao().insertAll(legacy.map { it.toEntity() })
            store.edit { p ->
                p.remove(Keys.legacyEvents)
                p[Keys.eventsMigrated] = true
            }
        }
    }

    // ------------------------------------------------------------ Estado pequeño

    /** Momento del último aviso real recibido del sistema (verifica que el receptor funciona). */
    val lastRealtime: Flow<Long?> = data.map { it[Keys.lastRealtime] }

    suspend fun markRealtime(timeMillis: Long) {
        store.edit { it[Keys.lastRealtime] = timeMillis }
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

    /** Última vez que se ejecutó la revisión en segundo plano. */
    val lastBackgroundRun: Flow<Long?> = data.map { it[Keys.lastBackground] }

    suspend fun markBackgroundRun(timeMillis: Long) {
        store.edit { it[Keys.lastBackground] = timeMillis }
    }

    suspend fun readLastAdmin(): Boolean? = store.data.first()[Keys.lastAdmin]?.let { it == 1 }

    suspend fun writeLastAdmin(active: Boolean) {
        store.edit { it[Keys.lastAdmin] = if (active) 1 else 0 }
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

    // ------------------------------------------------------------ Conversiones

    private fun clean(text: String): String = text.replace('|', ' ').replace('\n', ' ').replace('\r', ' ')

    private fun SecurityEvent.toEntity() = SecurityEventEntity(
        timeMillis = timeMillis, type = type.name, packageName = packageName, appLabel = appLabel,
        detail = detail, importance = importance.name, realtime = realtime,
    )

    private fun SecurityEventEntity.toModel(): SecurityEvent? {
        val eventType = SecurityEventType.values().firstOrNull { it.name == type } ?: return null
        val level = Importance.values().firstOrNull { it.name == importance } ?: Importance.INFO
        return SecurityEvent(timeMillis, eventType, packageName, appLabel, detail, level, realtime)
    }

    /** Formato antiguo (una línea por evento, del más viejo al más nuevo). */
    private fun parseLegacy(raw: String): List<SecurityEvent> =
        raw.lines().mapNotNull { line ->
            val p = line.split("|")
            if (p.size != 7) return@mapNotNull null
            val time = p[0].toLongOrNull() ?: return@mapNotNull null
            val type = SecurityEventType.values().firstOrNull { it.name == p[1] } ?: return@mapNotNull null
            val importance = Importance.values().firstOrNull { it.name == p[5] } ?: Importance.INFO
            SecurityEvent(time, type, p[2], p[3], p[4], importance, p[6] == "1")
        }
}
