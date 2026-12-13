@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.history

import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.security.AuthEventType
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.TabScreen
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

private fun categoryOf(type: SecurityEventType): HistoryCategory = when (type) {
    SecurityEventType.APP_NUEVA, SecurityEventType.APP_ACTUALIZADA,
    SecurityEventType.APP_ELIMINADA, SecurityEventType.BASE_INICIAL -> HistoryCategory.APLICACIONES
    SecurityEventType.ADMIN_ACTIVADO, SecurityEventType.ADMIN_DESACTIVACION_SOLICITADA,
    SecurityEventType.ADMIN_DESACTIVADO, SecurityEventType.RESTRICCION_CAMBIADA -> HistoryCategory.ADMINISTRACION
    SecurityEventType.USB_DEPURACION_ACTIVADA, SecurityEventType.USB_DEPURACION_DESACTIVADA -> HistoryCategory.USB
    SecurityEventType.SITIO_BLOQUEADO -> HistoryCategory.WEB
    SecurityEventType.REINICIO -> HistoryCategory.SISTEMA
}

private enum class PendingAction { EXPORTAR, BORRAR }

@Composable
fun HistoryScreen(auth: AuthRepository) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val log = remember { SecurityEventLog(context) }
    val events by log.events.collectAsState(initial = emptyList())
    val authEvents by auth.events.collectAsState(initial = emptyList())
    val authState by auth.state.collectAsState(initial = AuthState())
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    var query by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(HistoryCategory.TODOS) }
    var pin by remember { mutableStateOf<PendingAction?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    val all = remember(events, authEvents) {
        val fromApps = events.map { e ->
            HistoryItem(
                e.timeMillis, e.type.label,
                if (e.appLabel.isNotBlank()) "${e.appLabel} · ${e.packageName}" else categoryOf(e.type).label,
                e.detail, e.importance, categoryOf(e.type),
            )
        }
        val fromAccess = authEvents.map { e ->
            val importance = when (e.type) {
                AuthEventType.BLOQUEO_TEMPORAL -> Importance.ALTA
                AuthEventType.ACCESO_FALLIDO, AuthEventType.RECUPERACION_FALLIDA,
                AuthEventType.RECUPERACION_CORRECTA -> Importance.ATENCION
                else -> Importance.INFO
            }
            HistoryItem(e.timeMillis, e.type.label, "Acceso", "", importance, HistoryCategory.ACCESO)
        }
        (fromApps + fromAccess).sortedByDescending { it.time }
    }
    val shown = remember(all, query, category) { HistoryFilter.apply(all, query, category) }

    fun export() {
        val csv = HistoryFilter.toCsv(shown) { formatter.format(Date(it)) }
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Historial de APK Guardian")
            putExtra(Intent.EXTRA_TEXT, csv)
        }
        try {
            context.startActivity(Intent.createChooser(send, "Exportar historial"))
        } catch (e: Exception) { }
    }

    pin?.let { action ->
        PinVerifyDialog(
            auth = auth,
            title = if (action == PendingAction.EXPORTAR) "Exportar historial" else "Borrar historial",
            onDismiss = { pin = null },
            onVerified = {
                pin = null
                if (action == PendingAction.EXPORTAR) export() else confirmDelete = true
            },
        )
    }
    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Borrar historial") },
            text = {
                Text("Se borrarán los eventos de aplicaciones, administración y USB. El registro de acceso (intentos de PIN) no se puede borrar.")
            },
            confirmButton = {
                TextButton(onClick = { confirmDelete = false; scope.launch { log.clearEvents() } }) { Text("Borrar") }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text("Cancelar") } },
        )
    }

    TabScreen("Historial") {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            label = { Text("Buscar evento o aplicación") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            HistoryCategory.values().forEach { c ->
                FilterChip(selected = category == c, onClick = { category = c }, label = { Text(c.label) })
            }
        }

        if (shown.isEmpty()) {
            GuardianCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        if (all.isEmpty()) "Sin eventos registrados" else "Ningún evento coincide",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    Text(
                        if (all.isEmpty()) "Aquí aparecerán las aplicaciones nuevas, los cambios de administración, la depuración USB y la actividad de acceso."
                        else "Prueba con otra búsqueda o categoría.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            shown.take(100).forEach { item ->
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
            if (shown.size > 100) {
                Text(
                    "Se muestran los 100 más recientes de ${shown.size}.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = { if (authState.hasPin) pin = PendingAction.EXPORTAR else export() },
                enabled = shown.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text("Exportar") }
            OutlinedButton(
                onClick = { if (authState.hasPin) pin = PendingAction.BORRAR else confirmDelete = true },
                enabled = events.isNotEmpty(),
                modifier = Modifier.weight(1f),
            ) { Text("Borrar") }
        }
        Text(
            "Se guardan los últimos 200 eventos. La exportación comparte un texto CSV con lo que ves filtrado. " +
                "Una base de datos con migraciones llegará en la etapa final.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
