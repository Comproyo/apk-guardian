package com.apkguardian.features.usb

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SettingsMonitor
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.NumberedList
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusCard
import java.text.DateFormat
import java.util.Date

@Composable
fun UsbAdbScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val log = remember { SecurityEventLog(context) }
    val lastChange: Long? by log.adbChange.collectAsState(initial = null)
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(refresh) { SettingsMonitor.check(context) }

    val usb = remember(refresh) { SystemChecks.isUsbDebuggingEnabled(context) }
    val dev = remember(refresh) { SystemChecks.isDeveloperOptionsEnabled(context) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    DetailScaffold("Protección USB y ADB", onBack) {
        Text(
            "La depuración USB permite instalar apps y controlar el teléfono desde una computadora. Aquí ves su estado real y qué hacer.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle("Estado actual")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(
                    "Opciones de desarrollador",
                    when (dev) { true -> "Habilitadas"; false -> "Deshabilitadas"; null -> "No accesible" },
                )
                InfoRow(
                    "Depuración USB",
                    when (usb) { true -> "ENCENDIDA"; false -> "Apagada"; null -> "No accesible" },
                )
                InfoRow("Último cambio detectado", lastChange?.let { formatter.format(Date(it)) } ?: "Ninguno todavía")
            }
        }
        if (usb == true) {
            Text(
                "Está encendida: cualquiera con un cable y una computadora autorizada podría instalar apps. Apágala si no la necesitas.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
            )
        }

        OutlinedButton(
            onClick = {
                try {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DEVELOPMENT_SETTINGS))
                } catch (e: Exception) {
                    message = "Este teléfono no ofrece acceso directo. Búscalo en Ajustes > Sistema > Opciones de desarrollador."
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir opciones de desarrollador") }
        NumberedList(
            listOf(
                "Toca el botón de arriba.",
                "Apaga «Depuración USB».",
                "Si no vas a usarlas, apaga también «Opciones de desarrollador».",
            )
        )
        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        SectionTitle("Vigilancia")
        StatusCard(
            title = "Registro de cambios",
            detail = "Cada vez que la depuración USB se enciende o se apaga queda en el Historial, y con los avisos activados te llega una notificación.",
            status = ProtectionStatus.ACTIVADA,
        )

        SectionTitle("Límites")
        BulletList(
            listOf(
                "Una app normal no puede desactivar ADB ni impedir que la enciendan: solo detectarlo y avisarte.",
                "Una instalación hecha por USB aparece con origen «USB / ADB» en el administrador de aplicaciones.",
            )
        )
    }
}
