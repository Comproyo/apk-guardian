@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.parental

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.core.schedule.Days
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.core.schedule.TimeOfDay

@Composable
fun ScheduleEditorDialog(initial: Schedule?, onDismiss: () -> Unit, onSave: (Schedule) -> Unit) {
    var name by remember { mutableStateOf(initial?.name ?: "Descanso") }
    var days by remember { mutableIntStateOf(initial?.daysMask ?: Days.ALL) }
    var start by remember { mutableStateOf(TimeOfDay.format(initial?.startMinute ?: (22 * 60))) }
    var end by remember { mutableStateOf(TimeOfDay.format(initial?.endMinute ?: (6 * 60))) }
    var pause by remember { mutableStateOf(initial?.pauseInternet ?: true) }
    var enabled by remember { mutableStateOf(initial?.enabled ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Nuevo horario" else "Editar horario") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(30) },
                    label = { Text("Nombre") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                Text("Días", style = MaterialTheme.typography.labelLarge)
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Days.labels.forEachIndexed { index, label ->
                        FilterChip(
                            selected = Days.has(days, index + 1),
                            onClick = { days = days xor (1 shl index) },
                            label = { Text(label) },
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = start,
                        onValueChange = { start = it.take(5) },
                        label = { Text("Desde (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = end,
                        onValueChange = { end = it.take(5) },
                        label = { Text("Hasta (HH:MM)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f),
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Pausar también internet", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = pause, onCheckedChange = { pause = it })
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Horario activo", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Switch(checked = enabled, onCheckedChange = { enabled = it })
                }
                Text(
                    "Si «Hasta» es menor que «Desde», el horario cruza la medianoche (por ejemplo 22:00 a 06:00). " +
                        "La pausa de internet necesita la protección web encendida.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (error != null) {
                    Text(error.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val startMinute = TimeOfDay.parse(start)
                val endMinute = TimeOfDay.parse(end)
                when {
                    days == 0 -> error = "Elige al menos un día."
                    startMinute == null || endMinute == null -> error = "Escribe las horas como 22:30."
                    startMinute == endMinute -> error = "Elige dos horas distintas."
                    else -> onSave(
                        Schedule(
                            id = initial?.id ?: System.currentTimeMillis().toString(36),
                            name = name.trim().ifBlank { "Descanso" },
                            daysMask = days,
                            startMinute = startMinute,
                            endMinute = endMinute,
                            pauseInternet = pause,
                            enabled = enabled,
                        )
                    )
                }
            }) { Text("Guardar") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancelar") } },
    )
}
