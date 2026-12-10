package com.apkguardian.features.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.IconBadge
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.Reveal
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import java.text.DateFormat
import java.util.Date

@Composable
fun AccessScreen(
    auth: AuthRepository,
    onBack: () -> Unit,
    onCreatePin: () -> Unit,
    onChangePin: () -> Unit,
    onEmergency: () -> Unit,
) {
    val state by auth.state.collectAsState(initial = AuthState())
    val events by auth.events.collectAsState(initial = emptyList())
    val toggle = rememberRequirePinToggle(auth, state, onNeedCreatePin = onCreatePin)
    val active = state.hasPin && state.requireOnOpen
    val formatter = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT)

    DetailScaffold("PIN y acceso", onBack) {
        Reveal(0) {
            GuardianCard {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    IconBadge(Icons.Default.Lock, filled = true, size = 52)
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            when {
                                !state.hasPin -> "Todavía no hay un PIN."
                                state.requireOnOpen -> "Se pide el PIN al abrir la aplicación."
                                else -> "PIN guardado, pero no se pide al abrir."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        StatusBadge(if (active) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
                    }
                }
            }
        }

        if (!state.hasPin) {
            Button(onClick = onCreatePin, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                Text("Crear PIN")
            }
        } else {
            Reveal(1) {
                GuardianCard {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text("Pedir PIN al abrir", style = MaterialTheme.typography.titleSmall)
                            Text(
                                "Desactivarlo exige el PIN.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(checked = state.requireOnOpen, onCheckedChange = toggle)
                    }
                }
            }
            OutlinedButton(onClick = onChangePin, modifier = Modifier.fillMaxWidth()) { Text("Cambiar PIN") }
            OutlinedButton(onClick = onEmergency, modifier = Modifier.fillMaxWidth()) {
                Text(if (state.hasEmergency) "Código de emergencia: configurado" else "Configurar código de emergencia")
            }
        }

        SectionTitle("Qué protege y qué no")
        BulletList(
            listOf(
                "El PIN protege el acceso a esta aplicación y a su configuración.",
                "El PIN no impide desinstalar la aplicación desde Ajustes de Android.",
                "La app se bloquea de nuevo si pasa más de 30 segundos en segundo plano.",
                "Tras 5 intentos fallidos hay esperas que van aumentando.",
            )
        )

        SectionTitle("Actividad de acceso")
        if (events.isEmpty()) {
            Text(
                "Aún no hay actividad registrada.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            GuardianCard {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    events.take(10).forEach { event ->
                        InfoRow(event.type.label, formatter.format(Date(event.timeMillis)))
                    }
                }
            }
        }
    }
}
