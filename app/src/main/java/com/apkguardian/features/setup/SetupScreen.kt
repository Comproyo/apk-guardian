package com.apkguardian.features.setup

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle

private const val TOTAL_STEPS = 3

@Composable
fun SetupScreen(onBack: () -> Unit, onFinish: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    var understandsLimits by rememberSaveable { mutableStateOf(false) }
    var isOwner by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = step > 0) { step -= 1 }

    val canFinish = understandsLimits && isOwner

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        LinearProgressIndicator(
            progress = { (step + 1) / TOTAL_STEPS.toFloat() },
            modifier = Modifier.fillMaxWidth(),
            trackColor = MaterialTheme.colorScheme.primaryContainer,
        )
        Spacer(Modifier.height(12.dp))
        Text(
            "Paso ${step + 1} de $TOTAL_STEPS",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(12.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> StepHowItWorks()
                1 -> StepPermissions()
                else -> StepConfirm(
                    understandsLimits = understandsLimits,
                    onUnderstands = { understandsLimits = it },
                    isOwner = isOwner,
                    onOwner = { isOwner = it },
                )
            }
        }

        Spacer(Modifier.height(16.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedButton(
                onClick = { if (step == 0) onBack() else step -= 1 },
                modifier = Modifier.weight(1f).height(52.dp),
            ) { Text("Atrás") }
            Button(
                onClick = { if (step < TOTAL_STEPS - 1) step += 1 else onFinish() },
                enabled = step < TOTAL_STEPS - 1 || canFinish,
                modifier = Modifier.weight(1f).height(52.dp),
            ) { Text(if (step < TOTAL_STEPS - 1) "Continuar" else "Finalizar") }
        }
    }
}

@Composable
private fun StepHowItWorks() {
    Text("Qué puede y qué no puede hacer", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Android no permite que una aplicación normal bloquee por sí sola todas las instalaciones. Por eso APK Guardian separa dos niveles.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Sin Device Owner (disponible ahora)")
            BulletList(
                listOf(
                    "Supervisar aplicaciones instaladas e identificar su origen.",
                    "Analizar aplicaciones y archivos APK de forma local.",
                    "Mostrar el estado real de cada protección.",
                )
            )
        }
    }
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Con Device Owner (administración avanzada)")
            BulletList(
                listOf(
                    "Bloqueo real de instalaciones y de desinstalación.",
                    "Normalmente requiere un aprovisionamiento especial del dispositivo.",
                    "No se exige en este proyecto ni se activa automáticamente.",
                )
            )
        }
    }
}

@Composable
private fun StepPermissions() {
    Text("Permisos", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Esta versión no solicita ningún permiso. Cada permiso futuro se te explicará antes de pedirlo y podrás rechazarlo.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Permisos previstos (aún no se piden)")
            BulletList(
                listOf(
                    "Notificaciones: avisarte de aplicaciones nuevas o cambios.",
                    "Lista de aplicaciones instaladas: supervisar qué hay en el teléfono.",
                    "Servicio de VPN local: solo si activas la protección web.",
                )
            )
        }
    }
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTitle("Privacidad")
            BulletList(
                listOf(
                    "No se sube ningún dato ni APK a servidores externos sin tu autorización expresa.",
                    "No se usa accesibilidad ni se leen datos de otras aplicaciones.",
                )
            )
        }
    }
}

@Composable
private fun StepConfirm(
    understandsLimits: Boolean,
    onUnderstands: (Boolean) -> Unit,
    isOwner: Boolean,
    onOwner: (Boolean) -> Unit,
) {
    Text("Confirmación", style = MaterialTheme.typography.headlineSmall)
    Text(
        "Para terminar, confirma estos dos puntos.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    ConfirmRow(
        checked = understandsLimits,
        onChange = onUnderstands,
        text = "Entiendo que una protección solo se mostrará como activa cuando haya sido verificada, y que algunas requieren Device Owner.",
    )
    ConfirmRow(
        checked = isOwner,
        onChange = onOwner,
        text = "Soy el propietario o administrador legítimo de este dispositivo.",
    )
    Text(
        "La creación del PIN de administrador llega en la Etapa 3.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ConfirmRow(checked: Boolean, onChange: (Boolean) -> Unit, text: String) {
    GuardianCard(onClick = { onChange(!checked) }) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Checkbox(checked = checked, onCheckedChange = onChange)
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        }
    }
}
