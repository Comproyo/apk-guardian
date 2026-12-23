package com.apkguardian.features.setup

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import com.apkguardian.ui.components.Reveal
import com.apkguardian.ui.components.SectionTitle

private const val TOTAL_STEPS = 3

@Composable
fun SetupScreen(onBack: () -> Unit, onFinish: () -> Unit) {
    var step by rememberSaveable { mutableStateOf(0) }
    var understandsLimits by rememberSaveable { mutableStateOf(false) }
    var isOwner by rememberSaveable { mutableStateOf(false) }

    BackHandler(enabled = step > 0) { step -= 1 }

    val canFinish = understandsLimits && isOwner
    val progress by animateFloatAsState(
        targetValue = (step + 1) / TOTAL_STEPS.toFloat(),
        animationSpec = tween(500),
        label = "setupProgress",
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .systemBarsPadding()
            .padding(24.dp),
    ) {
        LinearProgressIndicator(
            progress = { progress },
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

        AnimatedContent(
            targetState = step,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val forward = targetState > initialState
                (slideInHorizontally(tween(420)) { if (forward) it / 3 else -it / 3 } + fadeIn(tween(420))) togetherWith
                    (slideOutHorizontally(tween(260)) { if (forward) -it / 3 else it / 3 } + fadeOut(tween(180)))
            },
            label = "setupStep",
        ) { current ->
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (current) {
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
    Reveal(0) { Text("Qué puede y qué no puede hacer", style = MaterialTheme.typography.headlineSmall) }
    Reveal(1) {
        Text(
            "Android no permite que una aplicación normal bloquee por sí sola todas las instalaciones. Por eso APK Guardian separa dos niveles.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Reveal(2) {
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Lo que sí hace APK Guardian")
                BulletList(
                    listOf(
                        "Proteger la app con PIN y código de emergencia.",
                        "Supervisar aplicaciones instaladas e identificar su origen.",
                        "Mostrar el estado real de cada protección.",
                    )
                )
            }
        }
    }
    Reveal(3) {
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Lo que Android no permite")
                BulletList(
                    listOf(
                        "Impedir que se instale una app, ni siquiera desde Google Play.",
                        "Impedir que se desinstale una app: solo se puede añadir un paso más.",
                        "Por eso APK Guardian supervisa, te avisa y te deja aprobar cada app nueva.",
                    )
                )
            }
        }
    }
}

@Composable
private fun StepPermissions() {
    Reveal(0) { Text("Permisos", style = MaterialTheme.typography.headlineSmall) }
    Reveal(1) {
        Text(
            "Android concede al instalar los permisos de ver las aplicaciones instaladas, usar internet y leer el DNS de tu red. Solo la VPN de la protección web pide tu autorización con una ventana de Android.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Reveal(2) {
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionTitle("Permisos")
                BulletList(
                    listOf(
                        "Internet: solo para actualizar las listas de dominios peligrosos, cuando tú lo pidas. No envía datos de tu teléfono.",
                        "Lista de aplicaciones instaladas (ya declarado): identificar apps nuevas y su origen. La lista no sale del teléfono.",
                        "VPN local: solo si activas la protección web. Filtra consultas DNS dentro del teléfono y no lee tu tráfico HTTPS.",
                    )
                )
            }
        }
    }
    Reveal(3) {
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
}

@Composable
private fun StepConfirm(
    understandsLimits: Boolean,
    onUnderstands: (Boolean) -> Unit,
    isOwner: Boolean,
    onOwner: (Boolean) -> Unit,
) {
    Reveal(0) { Text("Confirmación", style = MaterialTheme.typography.headlineSmall) }
    Reveal(1) {
        Text(
            "Para terminar, confirma estos dos puntos.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    Reveal(2) {
        ConfirmRow(
            checked = understandsLimits,
            onChange = onUnderstands,
            text = "Entiendo que una protección solo se mostrará como activa cuando haya sido verificada, y que Android no permite que una app normal bloquee instalaciones.",
        )
    }
    Reveal(3) {
        ConfirmRow(
            checked = isOwner,
            onChange = onOwner,
            text = "Soy el propietario o administrador legítimo de este dispositivo.",
        )
    }
    Reveal(4) {
        Text(
            "A continuación crearás tu PIN de administrador.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun ConfirmRow(checked: Boolean, onChange: (Boolean) -> Unit, text: String) {
    val container by animateColorAsState(
        targetValue = if (checked) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainer,
        animationSpec = tween(250),
        label = "confirmColor",
    )
    GuardianCard(onClick = { onChange(!checked) }, containerColor = container) {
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
