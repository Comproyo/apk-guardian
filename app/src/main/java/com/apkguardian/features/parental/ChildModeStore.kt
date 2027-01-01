package com.apkguardian.features.parental

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.core.schedule.ScheduleCodec
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.childStore by preferencesDataStore(name = "guardian_child")

/**
 * Aplicaciones permitidas en la pantalla infantil (el resto queda restringido) y aplicaciones nuevas
 * que el propietario ya revisó. «Revisada» no significa «permitida»: se puede revisar y mantener restringida.
 */
class ChildModeStore(context: Context) {
    private val store = context.applicationContext.childStore
    private val allowedKey = stringSetPreferencesKey("allowed")
    private val reviewedKey = stringSetPreferencesKey("reviewed")
    private val baselineKey = longPreferencesKey("review_baseline")
    private val schedulesKey = stringPreferencesKey("schedules")
    private val parentNameKey = stringPreferencesKey("parent_name")
    private val parentPhoneKey = stringPreferencesKey("parent_phone")

    private val data = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val allowed: Flow<Set<String>> = data.map { it[allowedKey] ?: emptySet() }
    val reviewed: Flow<Set<String>> = data.map { it[reviewedKey] ?: emptySet() }

    /** Horarios de descanso (hasta 20). */
    val schedules: Flow<List<Schedule>> = data.map { ScheduleCodec.decode(it[schedulesKey].orEmpty()) }

    val parentName: Flow<String> = data.map { it[parentNameKey].orEmpty() }
    val parentPhone: Flow<String> = data.map { it[parentPhoneKey].orEmpty() }

    suspend fun saveSchedules(list: List<Schedule>) {
        store.edit { it[schedulesKey] = ScheduleCodec.encode(list) }
    }

    /** Teléfono ya validado (o vacío para quitarlo). */
    suspend fun setParentContact(name: String, phone: String) {
        store.edit {
            it[parentNameKey] = name.trim().take(30)
            it[parentPhoneKey] = phone
        }
    }

    suspend fun setAllowed(packageName: String, allowed: Boolean) {
        store.edit { p ->
            val current = p[allowedKey] ?: emptySet()
            p[allowedKey] = if (allowed) current + packageName else current - packageName
        }
    }

    suspend fun setAll(packages: Set<String>) {
        store.edit { it[allowedKey] = packages }
    }

    suspend fun markReviewed(packageName: String) {
        store.edit { p -> p[reviewedKey] = (p[reviewedKey] ?: emptySet()) + packageName }
    }

    /**
     * Momento desde el que una app cuenta como «nueva». La primera vez es ahora, para que las apps
     * que ya tenías no aparezcan como pendientes.
     */
    suspend fun ensureBaseline(nowMillis: Long): Long {
        var result = nowMillis
        store.edit { p ->
            val current = p[baselineKey]
            if (current == null) p[baselineKey] = nowMillis else result = current
        }
        return result
    }
}
