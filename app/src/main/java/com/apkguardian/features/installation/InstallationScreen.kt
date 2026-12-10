package com.apkguardian.features.installation

import android.content.Context
import android.content.Intent
import android.os.UserManager
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.apps.AppEntry
import com.apkguardian.core.apps.AppMonitor
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private const val INSTALL_PERMISSION = "android.permission.REQUEST_INSTALL_PACKAGES"
private const val WEEK_MS = 7L * 24 * 60 * 60 * 1000

@Composable
fun InstallationScreen(onBack: () -> Unit, onOpenApp: (String) -> Unit, onOpenAdmin: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val log = remember { SecurityEventLog(context) }
    val lastRealtime: Long? by log.lastRealtime.collectAsState(initial = null)
    var entries by remember { mutableStateOf<List<AppEntry>?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val dpc = remember { DevicePolicyController(context) }
    val blockStatus = remember {
        when {
            !dpc.isDeviceOwner() -> ProtectionStatus.REQUIERE_DEVICE_OWNER
            dpc.hasRestriction(UserManager.DISALLOW_INSTALL_APPS) ||
                dpc.hasRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES) ||
                dpc.hasRestriction(UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY) -> ProtectionStatus.ACTIVADA
            else -> ProtectionStatus.DESACTIVADA
        }
    }
    val usb = remember { SystemChecks.isUsbDebuggingEnabled(context) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LaunchedEffect(Unit) {
        entries = withContext(Dispatchers.Default) { AppScanner.scanAll(context, includeSystem = false) }
    }

    DetailScaffold("Supervisión de instalaciones", onBack) {
        Text(
            "Android no permite que una app normal bloquee instalaciones. Aquí ves qué se puede hacer hoy y qué falta.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        StatusCard(
            title = "Bloqueo real de instalaciones",
            detail = "Solo es posible con Device Owner. Se configura en Administración avanzada.",
            status = blockStatus,
        )
        OutlinedButton(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir administración avanzada")
        }
        StatusCard(
            title = "Revisión al abrir la app",
            detail = "Compara las aplicaciones con la última revisión y registra las nuevas en el historial.",
            status = ProtectionStatus.ACTIVADA,
        )
        StatusCard(
            title = "Aviso en tiempo real",
            detail = lastRealtime?.let { "Verificado: el sistema avisó por última vez el ${formatter.format(Date(it))}." }
                ?: "Aún no se recibió ningún aviso del sistema. Instala o elimina una app para comprobarlo. Algunos fabricantes no lo entregan con la app cerrada.",
            status = if (lastRealtime != null) ProtectionStatus.ACTIVADA else ProtectionStatus.NO_VERIFICADA,
        )

        Button(
            onClick = {
                busy = true
                scope.launch {
                    val changes = AppMonitor.sync(context, realtime = false)
                    message = if (changes == 0) "Sin cambios desde la última revisión."
                    else "Se registraron $changes cambios. Míralos en Historial."
                    busy = false
                }
            },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Revisar ahora") }
        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        SectionTitle("Quién puede iniciar instalaciones")
        Text(
            "Estas aplicaciones declaran el permiso para instalar otras apps (navegadores, mensajería, gestores de archivos). " +
                "Quitarles el permiso en Ajustes es la mejor medida disponible sin Device Owner.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val list = entries
        if (list == null) {
            CircularProgressIndicator()
        } else {
            val requesters = list.filter { INSTALL_PERMISSION in it.facts.permissions }
                .sortedBy { it.facts.label.lowercase() }
            if (requesters.isEmpty()) {
                Text("Ninguna aplicación de usuario declara este permiso.", style = MaterialTheme.typography.bodyMedium)
            } else {
                GuardianCard {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        requesters.forEach { e -> InfoRow(e.facts.label, e.facts.source.label) }
                    }
                }
            }
        }
        OutlinedButton(onClick = { openUnknownSourcesSettings(context) }, modifier = Modifier.fillMaxWidth()) {
            Text("Revisar «Instalar apps desconocidas»")
        }

        SectionTitle("Instalaciones por USB o ADB")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(
                    "Depuración USB",
                    when (usb) { true -> "Habilitada"; false -> "Deshabilitada"; null -> "No accesible" },
                )
            }
        }
        BulletList(
            listOf(
                "Una app normal no puede desactivar ADB ni impedir instalaciones desde un ordenador autorizado.",
                "Si se instala algo por USB, aparecerá con origen «USB / ADB» en el administrador de aplicaciones.",
            )
        )

        SectionTitle("Instaladas en los últimos 7 días")
        if (list != null) {
            val recent = list.filter { it.facts.firstInstall > System.currentTimeMillis() - WEEK_MS }
                .sortedByDescending { it.facts.firstInstall }
                .take(10)
            if (recent.isEmpty()) {
                Text("No hay instalaciones recientes.", style = MaterialTheme.typography.bodyMedium)
            } else {
                GuardianCard {
                    Column(Modifier.padding(horizontal = 16.dp)) {
                        recent.forEach { e ->
                            InfoRow(e.facts.label, "${e.facts.source.label} · ${e.assessment.level.label}")
                        }
                    }
                }
            }
        }
    }
}

private fun openUnknownSourcesSettings(context: Context) {
    try {
        context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES))
    } catch (e: Exception) {
        try {
            context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS))
        } catch (e2: Exception) {
            // Este fabricante no ofrece esa pantalla.
        }
    }
}
