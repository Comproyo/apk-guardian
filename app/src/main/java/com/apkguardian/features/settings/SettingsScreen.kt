package com.apkguardian.features.settings

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.preferences.ThemeMode
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.TabScreen
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    prefs: AppPreferences,
    onOpenDiagnostics: () -> Unit,
    onRepeatSetup: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val mode by prefs.themeMode.collectAsState(initial = ThemeMode.SYSTEM)
    val lockTimeout by prefs.lockTimeoutMs.collectAsState(initial = 30_000L)

    TabScreen("Configuración") {
        SectionTitle("Apariencia")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                ThemeOption("Según el sistema", ThemeMode.SYSTEM, mode) { scope.launch { prefs.setThemeMode(it) } }
                ThemeOption("Claro", ThemeMode.LIGHT, mode) { scope.launch { prefs.setThemeMode(it) } }
                ThemeOption("Oscuro", ThemeMode.DARK, mode) { scope.launch { prefs.setThemeMode(it) } }
            }
        }

        SectionTitle("Bloqueo automático")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                LockOption("Al instante", 0L, lockTimeout) { scope.launch { prefs.setLockTimeoutMs(it) } }
                LockOption("Tras 30 segundos", 30_000L, lockTimeout) { scope.launch { prefs.setLockTimeoutMs(it) } }
                LockOption("Tras 2 minutos", 120_000L, lockTimeout) { scope.launch { prefs.setLockTimeoutMs(it) } }
            }
        }
        Text(
            "Es el tiempo que puedes salir de la app sin que vuelva a pedir el PIN. Si la cierras del todo, siempre lo pide.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle("Dispositivo")
        OutlinedButton(onClick = onOpenDiagnostics, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir diagnóstico")
        }
        OutlinedButton(onClick = onRepeatSetup, modifier = Modifier.fillMaxWidth()) {
            Text("Repetir configuración inicial")
        }

        SectionTitle("Acerca de")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow("Versión", appVersion(context))
                InfoRow("Etapa del proyecto", "9 de 9 (preparada, abierta)")
                InfoRow("Permisos", "Apps instaladas, internet (listas), VPN, reinicio, avisos")
            }
        }
    }
}

@Composable
private fun ThemeOption(label: String, option: ThemeMode, selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(option) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected == option, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}

@Suppress("DEPRECATION")
private fun appVersion(context: Context): String = try {
    context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida"
} catch (e: Exception) {
    "desconocida"
}

@Composable
private fun LockOption(label: String, value: Long, selected: Long, onSelect: (Long) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onSelect(value) }
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected == value, onClick = null)
        Text(label, style = MaterialTheme.typography.bodyLarge)
    }
}
