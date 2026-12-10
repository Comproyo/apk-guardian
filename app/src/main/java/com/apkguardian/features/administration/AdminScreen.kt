package com.apkguardian.features.administration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.admin.AdminReceiver
import com.apkguardian.core.admin.AdminRestrictions
import com.apkguardian.core.admin.DeviceOwnerGuide
import com.apkguardian.core.admin.DeviceOwnerReadiness
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.admin.Readiness
import com.apkguardian.core.compatibility.ProtectionStatus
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
import com.apkguardian.ui.components.NumberedList
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import com.apkguardian.ui.components.StatusCard
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Un bloqueo que se puede activar o desactivar cuando APK Guardian es Device Owner. */
private class Target(
    val title: String,
    val detail: String,
    val warning: String,
    val read: () -> Boolean,
    val write: (Boolean) -> Boolean,
)

@Composable
fun AdminScreen(
    auth: AuthRepository,
    onBack: () -> Unit,
    onOpenInstallation: () -> Unit,
    onOpenPlayStore: () -> Unit,
    onCreatePin: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val dp = remember { DevicePolicyController(context) }
    val log = remember { SecurityEventLog(context) }
    val authState by auth.state.collectAsState(initial = AuthState())
    var refresh by remember { mutableIntStateOf(0) }

    // Se vuelve a comprobar al regresar a la pantalla y cada 3 segundos mientras está abierta,
    // para que la opción 2 aparezca o desaparezca sola según el estado real.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            refresh += 1
        }
    }

    val isOwner = remember(refresh) { dp.isDeviceOwner() }
    val adminActive = remember(refresh) { dp.isAdminActive() }

    DetailScaffold("Administración avanzada", onBack) {
        StatusCard(
            title = "Device Owner",
            detail = if (isOwner) "APK Guardian es propietario del dispositivo. Los bloqueos reales están disponibles abajo."
            else "No está activo. Sigue la opción 1. Si no puedes activarlo, la opción 2 aparece debajo automáticamente.",
            status = if (isOwner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
        )

        if (isOwner) {
            OwnerPanel(
                dp = dp,
                log = log,
                refresh = refresh,
                hasPin = authState.hasPin,
                auth = auth,
                onCreatePin = onCreatePin,
                onChanged = { refresh += 1 },
            )
        } else {
            Option1Panel(context, dp, refresh)
            Option2Panel(
                dp = dp,
                adminActive = adminActive,
                hasPin = authState.hasPin,
                auth = auth,
                onChanged = { refresh += 1 },
                onOpenInstallation = onOpenInstallation,
                onOpenPlayStore = onOpenPlayStore,
            )
        }
    }
}

// ------------------------------------------------------------------ Opción 1

@Composable
private fun Option1Panel(context: android.content.Context, dp: DevicePolicyController, refresh: Int) {
    val clipboard = LocalClipboardManager.current
    val items = remember(refresh) { DeviceOwnerReadiness.evaluate(context) }
    val command = remember {
        DeviceOwnerGuide.command(context.packageName, AdminReceiver::class.java.name)
    }
    var copied by remember { mutableStateOf(false) }

    SectionTitle("Opción 1: Device Owner (recomendada)")
    Text(
        "Es la única forma de bloquear instalaciones y desinstalaciones de verdad. Lo activas tú desde una computadora; APK Guardian nunca lo hace por su cuenta.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Antes de empezar", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
            BulletList(
                listOf(
                    "Prueba primero en un teléfono de repuesto si tienes uno.",
                    "Haz una copia de tus fotos y chats.",
                    "Para salir, la app tiene un botón «Liberar» que devuelve el control. Sin él, la única salida sería restablecer el teléfono.",
                )
            )
        }
    }

    SectionTitle("¿Este teléfono está listo?")
    GuardianCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            items.forEach { ReadinessRow(it.title, it.detail, it.state) }
        }
    }

    SectionTitle("Pasos")
    NumberedList(
        listOf(
            "Quita temporalmente las cuentas del teléfono en Ajustes > Cuentas (Google, Samsung, Xiaomi, etc.). Podrás volver a agregarlas al final.",
            "Elimina perfiles extra: perfil de trabajo, Carpeta segura, segundo espacio, usuarios invitados.",
            "Activa Opciones de desarrollador (toca 7 veces «Número de compilación» en Acerca del teléfono) y enciende Depuración USB. En Xiaomi, Redmi y POCO activa también «Depuración USB (ajustes de seguridad)».",
            "Conecta el teléfono a tu computadora con ADB instalado y acepta el aviso de depuración en la pantalla.",
            "Ejecuta este comando en la computadora:",
        )
    )
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectionContainer {
                Text(command, style = MaterialTheme.typography.bodyMedium, fontFamily = FontFamily.Monospace)
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(command))
                    copied = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (copied) "Comando copiado" else "Copiar comando") }
        }
    }
    NumberedList(
        listOf(
            "Si dice «Success», vuelve aquí: esta pantalla lo detecta sola en unos segundos.",
            "Vuelve a agregar tus cuentas y apaga la Depuración USB.",
        ),
        start = 6,
    )
    Text(
        "Si el comando muestra un error de cuentas o usuarios, revisa los puntos marcados arriba y vuelve a intentarlo.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

@Composable
private fun ReadinessRow(title: String, detail: String, state: Readiness) {
    Row(
        modifier = Modifier.padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            when (state) {
                Readiness.OK -> Icons.Default.CheckCircle
                Readiness.PROBLEMA -> Icons.Default.Warning
                Readiness.VERIFICAR -> Icons.Default.Info
            },
            contentDescription = null,
            tint = if (state == Readiness.VERIFICAR) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                when (state) {
                    Readiness.OK -> "Correcto"
                    Readiness.PROBLEMA -> "Hay que corregirlo"
                    Readiness.VERIFICAR -> "Revísalo tú"
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (state == Readiness.PROBLEMA) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ------------------------------------------------------------------ Opción 2

@Composable
private fun Option2Panel(
    dp: DevicePolicyController,
    adminActive: Boolean,
    hasPin: Boolean,
    auth: AuthRepository,
    onChanged: () -> Unit,
    onOpenInstallation: () -> Unit,
    onOpenPlayStore: () -> Unit,
) {
    val context = LocalContext.current
    var message by remember { mutableStateOf<String?>(null) }
    var askingPin by remember { mutableStateOf(false) }

    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onChanged()
    }

    if (askingPin) {
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar administrador",
            onDismiss = { askingPin = false },
            onVerified = {
                askingPin = false
                message = if (dp.removeAdmin()) "Administrador desactivado." else "No se pudo desactivar."
                onChanged()
            },
        )
    }

    SectionTitle("Opción 2: si no puedes activar Device Owner")
    Text(
        "Aparece porque Device Owner no está activo. Es una protección más débil, pero funciona sin computadora y sin quitar cuentas.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("A. Administrador de dispositivo", style = MaterialTheme.typography.titleSmall)
            Text(
                "Mientras esté activo, APK Guardian no se puede desinstalar hasta desactivarlo antes en Ajustes. Además, cualquier intento de desactivarlo queda en el Historial.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            StatusBadge(if (adminActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
            if (!adminActive) {
                Button(
                    onClick = {
                        try {
                            launcher.launch(dp.addAdminIntent())
                        } catch (e: Exception) {
                            message = "Este teléfono no permitió abrir la pantalla de administradores."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Activar administrador") }
            } else {
                OutlinedButton(
                    onClick = {
                        if (hasPin) askingPin = true
                        else {
                            message = if (dp.removeAdmin()) "Administrador desactivado." else "No se pudo desactivar."
                            onChanged()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Desactivar administrador") }
            }
            Text(
                "Límite: es un obstáculo, no un bloqueo. Quien conozca el camino en Ajustes puede desactivarlo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (message != null) {
                Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
            }
        }
    }

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("B. Quitar el permiso de instalar apps", style = MaterialTheme.typography.titleSmall)
            Text(
                "Sin ese permiso, Chrome, WhatsApp, Telegram y los gestores de archivos no pueden iniciar una instalación. Es la medida más efectiva sin Device Owner.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenInstallation, modifier = Modifier.fillMaxWidth()) {
                Text("Ver quién puede instalar apps")
            }
        }
    }

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("C. Controles parentales de Google Play", style = MaterialTheme.typography.titleSmall)
            Text(
                "Exigen aprobación o limitan por edad lo que se instala desde Google Play. Se configuran en Google Play o con Family Link.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenPlayStore, modifier = Modifier.fillMaxWidth()) {
                Text("Ver la guía")
            }
        }
    }
}

// ------------------------------------------------------------------ Device Owner activo

@Composable
private fun OwnerPanel(
    dp: DevicePolicyController,
    log: SecurityEventLog,
    refresh: Int,
    hasPin: Boolean,
    auth: AuthRepository,
    onCreatePin: () -> Unit,
    onChanged: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var pendingEnable by remember { mutableStateOf<Target?>(null) }
    var pendingDisable by remember { mutableStateOf<Target?>(null) }
    var confirmRelease by remember { mutableStateOf(false) }
    var askPinRelease by remember { mutableStateOf(false) }

    val targets = remember(dp) {
        AdminRestrictions.all.map { spec ->
            Target(
                title = spec.title, detail = spec.detail, warning = spec.warning,
                read = { dp.hasRestriction(spec.key) },
                write = { on -> dp.setRestriction(spec.key, on) },
            )
        } + Target(
            title = "Proteger APK Guardian contra desinstalación",
            detail = "Solo esta app queda protegida: no se puede desinstalar mientras esté activo.",
            warning = "Para desinstalar APK Guardian tendrás que desactivar esta protección con tu PIN.",
            read = { dp.isUninstallProtected() },
            write = { on -> dp.setUninstallProtected(on) },
        )
    }

    fun record(title: String, enabled: Boolean) {
        scope.launch {
            log.append(
                listOf(
                    SecurityEvent(
                        System.currentTimeMillis(), SecurityEventType.RESTRICCION_CAMBIADA, "", "",
                        "$title: ${if (enabled) "activada" else "desactivada"}.", Importance.ATENCION, false,
                    )
                )
            )
        }
    }

    fun apply(target: Target, enable: Boolean) {
        val ok = target.write(enable)
        message = if (ok) "${target.title}: ${if (enable) "activada" else "desactivada"}."
        else "Android no permitió el cambio. El estado mostrado es el real."
        if (ok) record(target.title, enable)
        onChanged()
    }

    pendingEnable?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingEnable = null },
            title = { Text(t.title) },
            text = { Text(t.warning) },
            confirmButton = { TextButton(onClick = { pendingEnable = null; apply(t, true) }) { Text("Activar") } },
            dismissButton = { TextButton(onClick = { pendingEnable = null }) { Text("Cancelar") } },
        )
    }
    pendingDisable?.let { t ->
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar bloqueo",
            onDismiss = { pendingDisable = null },
            onVerified = { pendingDisable = null; apply(t, false) },
        )
    }
    if (askPinRelease) {
        PinVerifyDialog(
            auth = auth,
            title = "Liberar administración",
            onDismiss = { askPinRelease = false },
            onVerified = { askPinRelease = false; confirmRelease = true },
        )
    }
    if (confirmRelease) {
        AlertDialog(
            onDismissRequest = { confirmRelease = false },
            title = { Text("Liberar administración avanzada") },
            text = {
                Text("Se quitarán todos los bloqueos y APK Guardian dejará de ser Device Owner. Podrás volver a activarlo con el comando.")
            },
            confirmButton = {
                TextButton(onClick = {
                    confirmRelease = false
                    val ok = dp.releaseOwnership()
                    message = if (ok) "Administración liberada. El teléfono volvió a su control normal."
                    else "Android no permitió liberar la administración desde la app."
                    onChanged()
                }) { Text("Liberar") }
            },
            dismissButton = { TextButton(onClick = { confirmRelease = false }) { Text("Cancelar") } },
        )
    }

    if (!hasPin) {
        GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Crea un PIN antes de activar bloqueos. Sin PIN, cualquiera podría desactivarlos.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                Button(onClick = onCreatePin, modifier = Modifier.fillMaxWidth()) { Text("Crear PIN") }
            }
        }
    }

    SectionTitle("Bloqueos del sistema")
    Text(
        "Cada interruptor muestra el estado real que informa Android. Desactivar uno pide tu PIN.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    targets.forEach { t ->
        val checked = remember(refresh) { t.read() }
        GuardianCard {
            Row(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(t.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        t.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(
                    checked = checked,
                    enabled = hasPin,
                    onCheckedChange = { want -> if (want) pendingEnable = t else pendingDisable = t },
                )
            }
        }
    }
    if (message != null) {
        Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
    }

    SectionTitle("Salida de emergencia")
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Quita los bloqueos y devuelve el control normal del teléfono. No borra datos.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
                onClick = { if (hasPin) askPinRelease = true else confirmRelease = true },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Liberar administración avanzada") }
        }
    }
}
