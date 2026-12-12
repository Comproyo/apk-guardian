package com.apkguardian.core.compatibility

import android.content.Context
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Registra en el historial cuando la depuración USB se enciende o se apaga. */
object SettingsMonitor {
    private val mutex = Mutex()

    suspend fun check(context: Context) {
        mutex.withLock {
            val current = SystemChecks.isUsbDebuggingEnabled(context) ?: return@withLock
            val log = SecurityEventLog(context)
            val previous = log.readLastAdb()
            if (previous == null) {
                log.writeLastAdb(current, null)
                return@withLock
            }
            if (previous != current) {
                val now = System.currentTimeMillis()
                log.append(
                    listOf(
                        SecurityEvent(
                            now,
                            if (current) SecurityEventType.USB_DEPURACION_ACTIVADA else SecurityEventType.USB_DEPURACION_DESACTIVADA,
                            "", "",
                            if (current) "La depuración USB está encendida: permite instalar y controlar el teléfono desde una computadora."
                            else "La depuración USB se apagó.",
                            if (current) Importance.ALTA else Importance.INFO,
                            false,
                        )
                    )
                )
                log.writeLastAdb(current, now)
            }
        }
    }
}
