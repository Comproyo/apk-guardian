package com.apkguardian.core.compatibility

import android.content.Context
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Vigila cambios de configuración y los registra en el historial. Devuelve el evento nuevo, si lo hubo. */
object SettingsMonitor {
    private val mutex = Mutex()

    /** Depuración USB encendida o apagada. */
    suspend fun check(context: Context): SecurityEvent? = mutex.withLock {
        val current = SystemChecks.isUsbDebuggingEnabled(context) ?: return@withLock null
        val log = SecurityEventLog(context)
        val previous = log.readLastAdb()
        if (previous == null) {
            log.writeLastAdb(current, null)
            return@withLock null
        }
        if (previous == current) return@withLock null
        val now = System.currentTimeMillis()
        val event = SecurityEvent(
            now,
            if (current) SecurityEventType.USB_DEPURACION_ACTIVADA else SecurityEventType.USB_DEPURACION_DESACTIVADA,
            "", "",
            if (current) "La depuración USB está encendida: permite instalar y controlar el teléfono desde una computadora."
            else "La depuración USB se apagó.",
            if (current) Importance.ALTA else Importance.INFO,
            false,
        )
        log.append(listOf(event))
        log.writeLastAdb(current, now)
        event
    }

    /**
     * Administrador de dispositivo: si estaba activo y ya no lo está, se avisa aunque el sistema no haya
     * entregado el aviso. El receptor de administración actualiza este estado cuando sí lo entrega.
     */
    suspend fun checkAdmin(context: Context): SecurityEvent? = mutex.withLock {
        val active = DevicePolicyController(context).isAdminActive()
        val log = SecurityEventLog(context)
        val previous = log.readLastAdmin()
        log.writeLastAdmin(active)
        if (previous == true && !active) {
            val event = SecurityEvent(
                System.currentTimeMillis(), SecurityEventType.ADMIN_DESACTIVADO, "", "",
                "APK Guardian dejó de ser administrador (detectado en una revisión).", Importance.ALTA, false,
            )
            log.append(listOf(event))
            event
        } else {
            null
        }
    }
}
