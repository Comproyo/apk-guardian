package com.apkguardian.features.history

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.security.AuthEventType
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.TabScreen
import java.text.DateFormat
import java.util.Date

private data class HistoryItem(
    val time: Long,
    val title: String,
    val subtitle: String,
    val detail: String,
    val importance: Importance,
)

@Composable
fun HistoryScreen(auth: AuthRepository) {
    val context = LocalContext.current
    val log = remember { SecurityEventLog(context) }
    val events by log.events.collectAsState(initial = emptyList())
    val authEvents by auth.events.collectAsState(initial = emptyList())
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    val items = remember(events, authEvents) {
        val fromApps = events.map { e ->
            HistoryItem(
                e.timeMillis, e.type.label,
                if (e.appLabel.isNotBlank()) "${e.appLabel} · ${e.packageName}" else "Aplicaciones",
                e.detail, e.importance,
            )
        }
        val fromAccess = authEvents.map { e ->
            val importance = when (e.type) {
                AuthEventType.BLOQUEO_TEMPORAL -> Importance.ALTA
                AuthEventType.ACCESO_FALLIDO, AuthEventType.RECUPERACION_FALLIDA,
                AuthEventType.RECUPERACION_CORRECTA -> Importance.ATENCION
                else -> Importance.INFO
            }
            HistoryItem(e.timeMillis, e.type.label, "Acceso", "", importance)
        }
        (fromApps + fromAccess).sortedByDescending { it.time }.take(100)
    }

    TabScreen("Historial") {
        if (items.isEmpty()) {
            GuardianCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Sin eventos registrados", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Aquí aparecerán las aplicaciones nuevas, los cambios y la actividad de acceso.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            items.forEach { item ->
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row {
                            Text(item.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            Text(
                                item.importance.label,
                                style = MaterialTheme.typography.labelMedium,
                                color = if (item.importance == Importance.INFO) MaterialTheme.colorScheme.onSurfaceVariant
                                else MaterialTheme.colorScheme.primary,
                            )
                        }
                        Text(
                            item.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (item.detail.isNotBlank()) {
                            Text(item.detail, style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            formatter.format(Date(item.time)),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
        Text(
            "Se guardan los últimos 200 eventos de aplicaciones. La búsqueda, los filtros, la exportación y el borrado llegan en la Etapa 6.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
