package com.apkguardian.features.administration

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.apps.AppEntry
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val INSTALL_PERMISSION = "android.permission.REQUEST_INSTALL_PACKAGES"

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
    var installers by remember { mutableStateOf<List<AppEntry>?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(Unit) {
        installers = withContext(Dispatchers.Default) {
            AppScanner.scanAll(context, includeSystem = false)
                .filter { INSTALL_PERMISSION in it.facts.permissions }
                .sortedBy { it.facts.label.lowercase() }
        }
    }

    val adminActive = remember(refresh) { dp.isAdminActive() }
    val toggles = rememberAdminToggles(
        auth = auth, dp = dp, hasPin = authState.hasPin,
        onNeedPin = onCreatePin, onChanged = { refresh += 1 }, onMessage = { message = it },
    )

    DetailScaffold("Protección contra desinstalación", onBack) {
        Text(
            "Android no permite que una app normal bloquee instalaciones o desinstalaciones. Esto es lo que sí funciona, y funciona con todas tus cuentas puestas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Administrador de dispositivo", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Para desinstalar APK Guardian hay que desactivar antes este administrador. Cada intento queda en el Historial.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(checked = adminActive, onCheckedChange = toggles.uninstall)
                }
                StatusBadge(if (adminActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
                Text(
                    "Es un obstáculo, no un bloqueo: quien conozca el camino en Ajustes puede desactivarlo. Desactivarlo desde aquí pide tu PIN.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (!authState.hasPin) {
                    Button(onClick = onCreatePin, modifier = Modifier.fillMaxWidth()) {
                        Text("Crear PIN para poder activarlo")
                    }
                }
            }
        }

        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Quitar el permiso de instalar apps", style = MaterialTheme.typography.titleSmall)
                Text(
                    "Sin ese permiso, estas apps no pueden iniciar una instalación. Toca «Revisar» y apaga «Permitir desde esta fuente». Es la medida más efectiva contra los APK descargados.",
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

        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        SectionTitle("Límites")
        BulletList(
            listOf(
                "No se puede impedir que se instale o se desinstale una app: solo supervisar, avisar y dejarte aprobar.",
                "La aprobación de apps nuevas y el Modo infantil restringen el uso, no la instalación.",
                "El administrador no da a APK Guardian permiso para borrar datos ni bloquear el teléfono.",
            )
        )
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
