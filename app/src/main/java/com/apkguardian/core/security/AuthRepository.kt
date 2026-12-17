package com.apkguardian.core.security

import android.content.Context
import android.os.SystemClock
import android.util.Base64
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.IOException

private val Context.authStore by preferencesDataStore(name = "guardian_auth")

data class AuthState(
    val hasPin: Boolean = false,
    val hasEmergency: Boolean = false,
    val requireOnOpen: Boolean = false,
)

enum class AuthEventType(val label: String) {
    PIN_CREADO("PIN creado"),
    PIN_CAMBIADO("PIN cambiado"),
    ACCESO_CORRECTO("Acceso correcto"),
    ACCESO_FALLIDO("Intento de acceso fallido"),
    BLOQUEO_TEMPORAL("Bloqueo temporal por intentos fallidos"),
    PIN_AL_ABRIR_ACTIVADO("PIN al abrir activado"),
    PIN_AL_ABRIR_DESACTIVADO("PIN al abrir desactivado"),
    EMERGENCIA_CONFIGURADA("Código de emergencia configurado"),
    RECUPERACION_CORRECTA("Acceso recuperado con código de emergencia"),
    RECUPERACION_FALLIDA("Intento de recuperación fallido"),
}

data class AuthEvent(val timeMillis: Long, val type: AuthEventType)

sealed interface VerifyResult {
    data object Success : VerifyResult
    data class Wrong(val attemptsLeft: Int) : VerifyResult
    data class Locked(val remainingMs: Long) : VerifyResult
    data object NotConfigured : VerifyResult
    data object Failure : VerifyResult
}

private enum class Channel(val prefix: String, val freeAttempts: Int, val baseDelayMs: Long, val capMs: Long) {
    PIN("pin", 5, 30_000L, 3_600_000L),
    EMERGENCY("em", 3, 300_000L, 86_400_000L),
}

private fun Channel.str(name: String) = stringPreferencesKey("${prefix}_$name")
private fun Channel.lng(name: String) = longPreferencesKey("${prefix}_$name")
private fun Channel.int(name: String) = intPreferencesKey("${prefix}_$name")

private object K {
    val requireOpen = booleanPreferencesKey("require_on_open")
    val events = stringPreferencesKey("auth_events")
}

private const val MAX_EVENTS = 50

class AuthRepository(context: Context) {
    private val store = context.applicationContext.authStore
    private val mutex = Mutex()

    /** Solo en memoria: se activa tras verificar el código de emergencia. */
    @Volatile private var recoveryAuthorized = false

    private val data: Flow<Preferences> = store.data.catch { e ->
        if (e is IOException) emit(emptyPreferences()) else throw e
    }

    val state: Flow<AuthState> = data.map { p ->
        AuthState(
            hasPin = p[Channel.PIN.str("hash")] != null,
            hasEmergency = p[Channel.EMERGENCY.str("hash")] != null,
            requireOnOpen = p[K.requireOpen] ?: true,
        )
    }

    val events: Flow<List<AuthEvent>> = data.map { parseEvents(it[K.events].orEmpty()) }

    // ------------------------------------------------------------------ PIN

    suspend fun createPin(pin: String): Boolean = mutex.withLock {
        if (!PinPolicy.isValidFormat(pin) || PinPolicy.isWeak(pin)) return false
        val (salt, hash) = sealNew(pin) ?: return false
        store.edit { p ->
            p[Channel.PIN.str("salt")] = b64(salt)
            p[Channel.PIN.str("hash")] = b64(hash)
            p[K.requireOpen] = true
            resetChannel(p, Channel.PIN)
            addEvent(p, AuthEventType.PIN_CREADO)
        }
        true
    }

    suspend fun verifyPin(pin: String, logSuccess: Boolean = true): VerifyResult = mutex.withLock {
        verify(Channel.PIN, pin, if (logSuccess) AuthEventType.ACCESO_CORRECTO else null, AuthEventType.ACCESO_FALLIDO)
    }

    /** Verifica el PIN actual y, si es correcto, guarda el nuevo. */
    suspend fun changePin(current: String, newPin: String): VerifyResult = mutex.withLock {
        if (!PinPolicy.isValidFormat(newPin) || PinPolicy.isWeak(newPin)) return VerifyResult.Failure
        val result = verify(Channel.PIN, current, null, AuthEventType.ACCESO_FALLIDO)
        if (result != VerifyResult.Success) return result
        val (salt, hash) = sealNew(newPin) ?: return VerifyResult.Failure
        store.edit { p ->
            p[Channel.PIN.str("salt")] = b64(salt)
            p[Channel.PIN.str("hash")] = b64(hash)
            addEvent(p, AuthEventType.PIN_CAMBIADO)
        }
        VerifyResult.Success
    }

    suspend fun setRequireOnOpen(value: Boolean) = mutex.withLock {
        store.edit { p ->
            p[K.requireOpen] = value
            addEvent(p, if (value) AuthEventType.PIN_AL_ABRIR_ACTIVADO else AuthEventType.PIN_AL_ABRIR_DESACTIVADO)
        }
    }

    // ------------------------------------------------- Código de emergencia

    suspend fun setEmergencyCode(code: String): Boolean = mutex.withLock {
        val normalized = EmergencyCode.normalize(code)
        if (normalized.length < 12) return false
        val (salt, hash) = sealNew(normalized) ?: return false
        store.edit { p ->
            p[Channel.EMERGENCY.str("salt")] = b64(salt)
            p[Channel.EMERGENCY.str("hash")] = b64(hash)
            resetChannel(p, Channel.EMERGENCY)
            addEvent(p, AuthEventType.EMERGENCIA_CONFIGURADA)
        }
        true
    }

    suspend fun verifyEmergencyCode(code: String): VerifyResult = mutex.withLock {
        val result = verify(
            Channel.EMERGENCY, EmergencyCode.normalize(code),
            AuthEventType.RECUPERACION_CORRECTA, AuthEventType.RECUPERACION_FALLIDA,
        )
        recoveryAuthorized = result == VerifyResult.Success
        result
    }

    /**
     * Solo funciona justo después de verificar el código de emergencia.
     * El código es de un solo uso: se invalida y hay que generar uno nuevo.
     */
    suspend fun recoverWithNewPin(newPin: String): Boolean = mutex.withLock {
        if (!recoveryAuthorized) return false
        if (!PinPolicy.isValidFormat(newPin) || PinPolicy.isWeak(newPin)) return false
        val (salt, hash) = sealNew(newPin) ?: return false
        store.edit { p ->
            p[Channel.PIN.str("salt")] = b64(salt)
            p[Channel.PIN.str("hash")] = b64(hash)
            p[K.requireOpen] = true
            resetChannel(p, Channel.PIN)
            p.remove(Channel.EMERGENCY.str("salt"))
            p.remove(Channel.EMERGENCY.str("hash"))
            resetChannel(p, Channel.EMERGENCY)
            addEvent(p, AuthEventType.PIN_CAMBIADO)
        }
        recoveryAuthorized = false
        true
    }

    // ------------------------------------------------------------- Interno

    private suspend fun sealNew(secret: String): Pair<ByteArray, ByteArray>? = try {
        withContext(Dispatchers.Default) {
            val salt = PinCrypto.newSalt()
            salt to PinCrypto.seal(secret, salt)
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private suspend fun verify(
        channel: Channel,
        secret: String,
        okEvent: AuthEventType?,
        failEvent: AuthEventType,
    ): VerifyResult {
        val prefs = store.data.first()
        val saltText = prefs[channel.str("salt")]
        val hashText = prefs[channel.str("hash")]
        if (saltText == null || hashText == null) return VerifyResult.NotConfigured

        val remaining = lockRemaining(prefs, channel)
        if (remaining > 0) return VerifyResult.Locked(remaining)

        val ok = try {
            withContext(Dispatchers.Default) {
                PinCrypto.matches(secret, unb64(saltText), unb64(hashText))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return VerifyResult.Failure
        }

        if (ok) {
            store.edit { p ->
                resetChannel(p, channel)
                if (okEvent != null) addEvent(p, okEvent)
            }
            return VerifyResult.Success
        }

        var result: VerifyResult = VerifyResult.Wrong(0)
        store.edit { p ->
            val fails = (p[channel.int("fails")] ?: 0) + 1
            p[channel.int("fails")] = fails
            addEvent(p, failEvent)
            if (fails >= channel.freeAttempts) {
                val exponent = minOf(fails - channel.freeAttempts, 20)
                val delay = minOf(channel.baseDelayMs * (1L shl exponent), channel.capMs)
                val wall = System.currentTimeMillis()
                val elapsed = SystemClock.elapsedRealtime()
                p[channel.lng("lock_wall")] = wall + delay
                p[channel.lng("lock_elapsed")] = elapsed + delay
                p[channel.lng("lock_start")] = elapsed
                addEvent(p, AuthEventType.BLOQUEO_TEMPORAL)
                result = VerifyResult.Locked(delay)
            } else {
                result = VerifyResult.Wrong(channel.freeAttempts - fails)
            }
        }
        return result
    }

    /**
     * Combina reloj de pared y reloj monotónico. Retrasar el reloj del teléfono no sirve
     * mientras no se reinicie. La espera nunca supera el tope del canal.
     */
    private fun lockRemaining(p: Preferences, channel: Channel): Long {
        val untilWall = p[channel.lng("lock_wall")] ?: return 0L
        val untilElapsed = p[channel.lng("lock_elapsed")] ?: 0L
        val start = p[channel.lng("lock_start")] ?: 0L
        val wall = System.currentTimeMillis()
        val elapsed = SystemClock.elapsedRealtime()
        val byWall = untilWall - wall
        val byElapsed = if (elapsed >= start) untilElapsed - elapsed else 0L
        return maxOf(0L, minOf(maxOf(byWall, byElapsed), channel.capMs))
    }

    private fun resetChannel(p: MutablePreferences, channel: Channel) {
        p.remove(channel.int("fails"))
        p.remove(channel.lng("lock_wall"))
        p.remove(channel.lng("lock_elapsed"))
        p.remove(channel.lng("lock_start"))
    }

    private fun addEvent(p: MutablePreferences, type: AuthEventType) {
        val lines = p[K.events].orEmpty().lines().filter { it.isNotBlank() }
        val updated = (lines + "${System.currentTimeMillis()}|${type.name}").takeLast(MAX_EVENTS)
        p[K.events] = updated.joinToString("\n")
    }

    private fun parseEvents(raw: String): List<AuthEvent> =
        raw.lines().mapNotNull { line ->
            val parts = line.split("|")
            if (parts.size != 2) return@mapNotNull null
            val time = parts[0].toLongOrNull() ?: return@mapNotNull null
            val type = AuthEventType.values().firstOrNull { it.name == parts[1] } ?: return@mapNotNull null
            AuthEvent(time, type)
        }.reversed()

    private fun b64(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun unb64(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)
}

/**
 * Sesión en memoria: se pierde si el proceso muere. La hora a la que se salió de la app se guarda aquí,
 * no en la pantalla, para que cerrar la app desde Recientes no se salte el PIN.
 */
object SessionLock {
    var unlocked: Boolean by mutableStateOf(false)

    /** Tiempo fuera de la app tras el cual se vuelve a pedir el PIN. */
    @Volatile var timeoutMs: Long = 30_000L

    @Volatile private var leftAt: Long = LockPolicy.NEVER_LEFT

    fun unlock() {
        unlocked = true
        leftAt = LockPolicy.NEVER_LEFT
    }

    fun markLeft() {
        leftAt = SystemClock.elapsedRealtime().coerceAtLeast(1L)
    }

    fun lockIfExpired() {
        if (LockPolicy.shouldLock(leftAt, SystemClock.elapsedRealtime(), timeoutMs)) unlocked = false
        leftAt = LockPolicy.NEVER_LEFT
    }

    fun lockNow() {
        unlocked = false
        leftAt = LockPolicy.NEVER_LEFT
    }
}
