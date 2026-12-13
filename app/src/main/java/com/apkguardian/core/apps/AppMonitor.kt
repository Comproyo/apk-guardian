package com.apkguardian.core.apps

import android.content.Context
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

/**
 * Detecta aplicaciones nuevas, actualizadas o eliminadas comparando con la última revisión.
 * Se ejecuta al abrir la app, a petición del usuario y cuando el sistema avisa de un cambio.
 */
object AppMonitor {
    private val mutex = Mutex()
    private const val MAX_EVENTS_PER_SYNC = 30

    /** Devuelve cuántos eventos nuevos se registraron. [realtime] = lo disparó un aviso del sistema. */
    suspend fun sync(context: Context, realtime: Boolean): Int = syncEvents(context, realtime).size

    /** Igual que [sync], pero devuelve los eventos registrados (para decidir si avisar). */
    suspend fun syncEvents(context: Context, realtime: Boolean): List<SecurityEvent> = mutex.withLock {
        withContext(Dispatchers.Default) {
            val log = SecurityEventLog(context)
            val now = System.currentTimeMillis()
            if (realtime) log.markRealtime(now)

            val current = AppScanner.userAppsSnapshot(context)
            val previous = log.readSnapshot()
            if (previous == null) {
                log.writeSnapshot(current)
                log.append(
                    listOf(
                        SecurityEvent(
                            now, SecurityEventType.BASE_INICIAL, "", "",
                            "Se registraron ${current.size} aplicaciones como punto de partida. Las nuevas se compararán con esta lista.",
                            Importance.INFO, realtime,
                        )
                    )
                )
                return@withContext emptyList<SecurityEvent>()
            }

            val events = mutableListOf<SecurityEvent>()
            for ((pkg, value) in current) {
                val before = previous[pkg]
                when {
                    before == null -> events += newAppEvent(context, pkg, value.second, now, realtime)
                    before.first != value.first -> events += SecurityEvent(
                        now, SecurityEventType.APP_ACTUALIZADA, pkg, value.second,
                        "Se actualizó el ${formatDate(value.first)}.", Importance.INFO, realtime,
                    )
                }
            }
            for ((pkg, value) in previous) {
                if (pkg !in current) {
                    events += SecurityEvent(
                        now, SecurityEventType.APP_ELIMINADA, pkg, value.second,
                        "Ya no está instalada.", Importance.INFO, realtime,
                    )
                }
            }

            log.writeSnapshot(current)
            val appended = events.take(MAX_EVENTS_PER_SYNC)
            log.append(appended)
            appended
        }
    }

    private fun newAppEvent(context: Context, pkg: String, label: String, now: Long, realtime: Boolean): SecurityEvent {
        val facts = AppScanner.details(context, pkg)
        if (facts == null) {
            return SecurityEvent(
                now, SecurityEventType.APP_NUEVA, pkg, label,
                "No se pudieron leer sus datos.", Importance.ATENCION, realtime,
            )
        }
        val assessment = RiskAnalyzer.assess(facts)
        val importance = when (assessment.level) {
            RiskLevel.ALTO -> Importance.ALTA
            RiskLevel.MEDIO, RiskLevel.SIN_INFORMACION -> Importance.ATENCION
            RiskLevel.BAJO -> Importance.INFO
        }
        val detail = buildString {
            append("Origen: ${facts.source.label}. ")
            append("${assessment.level.label}. ")
            append("Instalada el ${formatDate(facts.firstInstall)}.")
        }
        return SecurityEvent(now, SecurityEventType.APP_NUEVA, pkg, facts.label, detail, importance, realtime)
    }

    private fun formatDate(millis: Long): String =
        DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(millis))
}
