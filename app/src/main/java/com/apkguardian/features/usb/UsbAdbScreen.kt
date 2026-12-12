package com.apkguardian.features.usb

import android.content.Intent
import android.os.UserManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SettingsMonitor
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.NumberedList
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusCard
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun UsbAdbScreen(auth: AuthRepository, onBack: () -> Unit, onCreatePin: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dp = remember { DevicePolicyController(context) }
    val log = remember { SecurityEventLog(context) }
    val authState by auth.state.collectAsState(initial = AuthState())
    val lastChange: Long? by log.adbChange.collectAsState(initial = null)
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    var confirmOn by remember { mutableStateOf(false) }
    var askPinOff by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(refresh) { SettingsMonitor.check(context) }

    val usb = remember(refresh) { SystemChecks.isUsbDebuggingEnabled(context) }
    val dev = remember(refresh) { SystemChecks.isDeveloperOptionsEnabled(context) }
    val owner = remember(refresh) { dp.isDeviceOwner() }
    val blocked = remember(refresh) { owner && dp.hasRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    fun setBlock(on: Boolean) {
        val ok = dp.setRestriction(UserManager.DISALLOW_DEBUGGING_FEATURES, on)
        message = if (ok) "Bloqueo de depuración USB: ${if (on) "activado" else "desactivado"}."
        else "Android no permitió el cambio. El estado mostrado es el real."
        if (ok) {
            scope.launch {
                log.append(
                    listOf(
                        SecurityEvent(
                            System.currentTimeMillis(), SecurityEventType.RESTRICCION_CAMBIADA, "", "",
                            "Bloqueo de la depuración USB: ${if (on) "activado" else "desactivado"}.",
                            Importance.ATENCION, false,
                        )
                    )
                )
            }
        }
        refresh += 1
    }

    if (confirmOn) {
        AlertDialog(
            onDismissRequest = { confirmOn = false },
            title = { Text("Bloquear la depuración USB") },
            text = {
                Text(
                    "Nadie podrá encender la depuración USB. Tampoco podrás usar ADB, ni siquiera el asistente de Device Owner, " +
                        "hasta desactivar este bloqueo con tu PIN."
                )
            },
            confirmButton = { TextButton(onClick = { confirmOn = false; setBlock(true) }) { Text("Bloquear") } },
            dismissButton = { TextButton(onClick = { confirmOn = false }) { Text("Cancelar") } },
        )
    }
    if (askPinOff) {
        PinVerifyDialog(
            auth = auth,
            title = "Desbloquear depuración USB",
            onDismiss = { askPinOff = false },
            onVerified = { askPinOff = false; setBlock(false) },
        )
    }

    DetailScaffold("Protección USB y ADB", onBack) {
        Text(
            "La depuración USB permite instalar apps y controlar el teléfono desde una computadora. Aquí ves su estado real y qué se puede hacer.",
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

        SectionTitle("Vigilancia")
        StatusCard(
            title = "Registro de cambios",
            detail = "Cada vez que la depuración USB se enciende o se apaga queda en el Historial. Se detecta al abrir la app y mientras está abierta; en segundo plano llegará en la Etapa 7.",
            status = ProtectionStatus.ACTIVADA,
        )

        SectionTitle("Bloqueo real (Device Owner)")
        if (!owner) {
            StatusCard(
                title = "Impedir que la enciendan",
                detail = "Android solo permite bloquear la depuración USB a una app que sea Device Owner. Hoy no está activo.",
                status = ProtectionStatus.REQUIERE_DEVICE_OWNER,
            )
        } else {
            GuardianCard {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Bloquear la depuración USB", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Nadie podrá encenderla. Apagarlo pide tu PIN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = blocked,
                        enabled = authState.hasPin,
                        onCheckedChange = { want -> if (want) confirmOn = true else askPinOff = true },
                    )
                }
            }
            if (!authState.hasPin) {
                Button(onClick = onCreatePin, modifier = Modifier.fillMaxWidth()) { Text("Crear PIN para activar bloqueos") }
            }
        }

        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        SectionTitle("Límites")
        BulletList(
            listOf(
                "Una app normal no puede desactivar ADB ni impedir instalaciones desde una computadora autorizada.",
                "Una instalación hecha por USB aparece con origen «USB / ADB» en el administrador de aplicaciones.",
                "El control de acceso físico por USB (modo de carga o archivos) no se puede ejecutar sin privilegios.",
            )
        )
    }
}
