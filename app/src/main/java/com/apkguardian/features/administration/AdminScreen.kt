package com.apkguardian.features.administration

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import com.apkguardian.core.admin.AdminRestrictions
import com.apkguardian.core.admin.DeviceOwnerReadiness
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.admin.Readiness
import com.apkguardian.core.apps.AppEntry
import com.apkguardian.core.apps.AppScanner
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
import com.apkguardian.ui.components.Reveal
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import com.apkguardian.ui.components.StatusCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val SCRIPT_COMMAND =
    "powershell -ExecutionPolicy Bypass -File .\\tools\\activar-device-owner.ps1"
private const val INSTALL_PERMISSION = "android.permission.REQUEST_INSTALL_PACKAGES"

/** Un bloqueo individual (Device Owner activo). */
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
    val dp = remember { DevicePolicyController(context) }
    val authState by auth.state.collectAsState(initial = AuthState())
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    // Se vuelve a comprobar al volver a la pantalla y cada 3 s mientras está abierta: la opción 2
    // aparece o desaparece sola según el estado real de Device Owner.
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(Unit) {
        while (true) {
            delay(3000)
            refresh += 1
        }
    }

    val isOwner = remember(refresh) { dp.isDeviceOwner() }
    val adminActive = remember(refresh) { dp.isAdminActive() }
    val toggles = rememberAdminToggles(
        auth = auth, dp = dp, hasPin = authState.hasPin,
        onNeedPin = onCreatePin, onChanged = { refresh += 1 }, onMessage = { message = it },
    )

    DetailScaffold("Administración avanzada", onBack) {
        Reveal(0) {
            StatusCard(
                title = "Device Owner",
                detail = if (isOwner) "Activo. Elige un perfil de protección o ajusta cada bloqueo."
                else "No está activo. Prueba la opción 1; si no se puede, la opción 2 funciona con tus cuentas puestas.",
                status = if (isOwner) ProtectionStatus.ACTIVADA else ProtectionStatus.REQUIERE_DEVICE_OWNER,
            )
        }

        if (isOwner) {
            OwnerPanel(
                dp = dp, refresh = refresh, hasPin = authState.hasPin, auth = auth,
                toggles = toggles, onCreatePin = onCreatePin, onChanged = { refresh += 1 },
                onMessage = { message = it },
            )
        } else {
            Option1Panel(context, refresh)
            Option2Panel(
                adminActive = adminActive,
                toggles = toggles,
                onOpenInstallation = onOpenInstallation,
                onOpenPlayStore = onOpenPlayStore,
            )
        }

        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}

// ------------------------------------------------------------------ Opción 1

@Composable
private fun Option1Panel(context: Context, refresh: Int) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    var showRequirements by remember { mutableStateOf(false) }
    var showManual by remember { mutableStateOf(false) }

    SectionTitle("Opción 1: Device Owner")
    Text(
        "Es la única forma de bloquear instalaciones y desinstalaciones de verdad. Con un solo comando en tu computadora, un asistente hace el resto.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                "Pruébalo primero con tus cuentas puestas",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
                "Android suele rechazarlo si hay cuentas (Google, Xiaomi, Samsung, Motorola), pero algunas son compatibles. " +
                    "El asistente lo intenta sin quitar nada y, si falla, te dice exactamente cuál lo impide.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
        }
    }

    NumberedList(
        listOf(
            "En el teléfono: activa Opciones de desarrollador > Depuración USB y conéctalo por cable a tu computadora. En Xiaomi, Redmi y POCO activa también «Depuración USB (ajustes de seguridad)».",
            "En la computadora, abre PowerShell en la carpeta del proyecto y ejecuta:",
        )
    )
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            SelectionContainer {
                Text(SCRIPT_COMMAND, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
            OutlinedButton(
                onClick = {
                    clipboard.setText(AnnotatedString(SCRIPT_COMMAND))
                    copied = true
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text(if (copied) "Comando copiado" else "Copiar comando") }
            Text(
                "También puedes hacer doble clic en tools\\activar-device-owner.cmd.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
    NumberedList(
        listOf("Cuando diga «LISTO», vuelve aquí: esta pantalla lo detecta sola en unos segundos."),
        start = 3,
    )

    TextButton(onClick = { showRequirements = !showRequirements }) {
        Text(if (showRequirements) "Ocultar requisitos de este teléfono" else "Ver requisitos de este teléfono")
    }
    AnimatedVisibility(
        visible = showRequirements,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        val items = remember(refresh) { DeviceOwnerReadiness.evaluate(context) }
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                items.forEach { ReadinessRow(it.title, it.detail, it.state) }
            }
        }
    }

    TextButton(onClick = { showManual = !showManual }) {
        Text(if (showManual) "Ocultar el método manual" else "Prefiero hacerlo a mano")
    }
    AnimatedVisibility(
        visible = showManual,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val manual = "adb shell dpm set-device-owner com.apkguardian/.admin.AdminReceiver"
            SelectionContainer {
                Text(manual, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
            }
            OutlinedButton(
                onClick = { clipboard.setText(AnnotatedString(manual)) },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Copiar comando de ADB") }
        }
    }

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Si Android rechaza el comando por las cuentas", style = MaterialTheme.typography.titleSmall)
            BulletList(
                listOf(
                    "No existe un método oficial para saltarse esa regla.",
                    "Puedes quitar las cuentas solo un momento, ejecutar el asistente y volver a agregarlas. Haz copia de tus datos antes.",
                    "O no quitar nada y usar la opción 2, que aparece más abajo.",
                )
            )
        }
    }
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
            Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
    adminActive: Boolean,
    toggles: AdminToggles,
    onOpenInstallation: () -> Unit,
    onOpenPlayStore: () -> Unit,
) {
    val context = LocalContext.current
    var installers by remember { mutableStateOf<List<AppEntry>?>(null) }

    LaunchedEffect(Unit) {
        installers = withContext(Dispatchers.Default) {
            AppScanner.scanAll(context, includeSystem = false)
                .filter { INSTALL_PERMISSION in it.facts.permissions }
                .sortedBy { it.facts.label.lowercase() }
        }
    }

    SectionTitle("Opción 2: sin Device Owner")
    Text(
        "Aparece porque Device Owner no está activo. Funciona con todas tus cuentas puestas, sin computadora y sin quitar nada. Es más débil, pero es real.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text("Protección contra desinstalación", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Para desinstalar APK Guardian hay que desactivar antes el administrador. Cada intento queda en el Historial.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Switch(checked = adminActive, onCheckedChange = toggles.uninstall)
            }
            StatusBadge(if (adminActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
            Text(
                "Es un obstáculo, no un bloqueo: quien conozca el camino en Ajustes puede desactivarlo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Quitar el permiso de instalar apps", style = MaterialTheme.typography.titleSmall)
            Text(
                "Sin ese permiso, estas apps no pueden iniciar una instalación. Toca «Revisar» y apaga «Permitir desde esta fuente». Es la medida más efectiva sin Device Owner.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            val list = installers
            when {
                list == null -> Text("Buscando aplicaciones...", style = MaterialTheme.typography.bodySmall)
                list.isEmpty() -> Text("Ninguna aplicación de usuario declara este permiso.", style = MaterialTheme.typography.bodySmall)
                else -> list.take(10).forEach { entry ->
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(entry.facts.label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        OutlinedButton(onClick = { openInstallPermission(context, entry.facts.packageName) }) {
                            Text("Revisar")
                        }
                    }
                }
            }
            OutlinedButton(onClick = onOpenInstallation, modifier = Modifier.fillMaxWidth()) {
                Text("Ver todas y el estado de la supervisión")
            }
        }
    }

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Controles parentales de Google Play y Family Link", style = MaterialTheme.typography.titleSmall)
            Text(
                "Exigen aprobación o limitan por edad lo que se instala desde Google Play. Funcionan con tu cuenta de Google puesta.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(onClick = onOpenPlayStore, modifier = Modifier.fillMaxWidth()) { Text("Ver la guía") }
        }
    }
}

private fun openInstallPermission(context: Context, packageName: String) {
    try {
        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")))
        } catch (e2: Exception) {
            // Este fabricante no ofrece esa pantalla.
        }
    }
}

// ------------------------------------------------------------------ Device Owner activo

@Composable
private fun OwnerPanel(
    dp: DevicePolicyController,
    refresh: Int,
    hasPin: Boolean,
    auth: AuthRepository,
    toggles: AdminToggles,
    onCreatePin: () -> Unit,
    onChanged: () -> Unit,
    onMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val log = remember { SecurityEventLog(context) }
    var showAdvanced by remember { mutableStateOf(false) }
    var pendingEnable by remember { mutableStateOf<Target?>(null) }
    var pendingDisable by remember { mutableStateOf<Target?>(null) }
    var confirmRelease by remember { mutableStateOf(false) }
    var askPinRelease by remember { mutableStateOf(false) }

    val current = remember(refresh) { AdminPresets.current(dp) }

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

    fun applyTarget(target: Target, enable: Boolean) {
        val ok = target.write(enable)
        onMessage(
            if (ok) "${target.title}: ${if (enable) "activada" else "desactivada"}."
            else "Android no permitió el cambio. El estado mostrado es el real."
        )
        if (ok) {
            scope.launch {
                log.append(
                    listOf(
                        SecurityEvent(
                            System.currentTimeMillis(), SecurityEventType.RESTRICCION_CAMBIADA, "", "",
                            "${target.title}: ${if (enable) "activada" else "desactivada"}.", Importance.ATENCION, false,
                        )
                    )
                )
            }
        }
        onChanged()
    }

    pendingEnable?.let { t ->
        AlertDialog(
            onDismissRequest = { pendingEnable = null },
            title = { Text(t.title) },
            text = { Text(t.warning) },
            confirmButton = { TextButton(onClick = { pendingEnable = null; applyTarget(t, true) }) { Text("Activar") } },
            dismissButton = { TextButton(onClick = { pendingEnable = null }) { Text("Cancelar") } },
        )
    }
    pendingDisable?.let { t ->
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar bloqueo",
            onDismiss = { pendingDisable = null },
            onVerified = { pendingDisable = null; applyTarget(t, false) },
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
            text = { Text("Se quitarán todos los bloqueos y APK Guardian dejará de ser Device Owner. No se borra ningún dato.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRelease = false
                    val ok = dp.releaseOwnership()
                    onMessage(
                        if (ok) "Administración liberada. El teléfono volvió a su control normal."
                        else "Android no permitió liberar la administración desde la app."
                    )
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

    SectionTitle("Protección en un toque")
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                "Ahora: ${current.label}",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(Preset.APAGADA, Preset.RECOMENDADA, Preset.MAXIMA).forEach { p ->
                    val selected = current == p
                    if (selected) {
                        Button(onClick = { toggles.preset(p) }, modifier = Modifier.weight(1f)) {
                            Text(p.label, maxLines = 1)
                        }
                    } else {
                        OutlinedButton(onClick = { toggles.preset(p) }, modifier = Modifier.weight(1f)) {
                            Text(p.label, maxLines = 1)
                        }
                    }
                }
            }
            BulletList(
                listOf(
                    "Recomendada: bloquea instalar APK desde archivos y protege APK Guardian. Google Play sigue funcionando.",
                    "Máxima: además bloquea todas las instalaciones, las desinstalaciones, forzar detención y la depuración USB.",
                    "Apagar pide tu PIN.",
                )
            )
        }
    }

    TextButton(onClick = { showAdvanced = !showAdvanced }) {
        Text(if (showAdvanced) "Ocultar controles individuales" else "Controles individuales")
    }
    AnimatedVisibility(
        visible = showAdvanced,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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
        }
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
