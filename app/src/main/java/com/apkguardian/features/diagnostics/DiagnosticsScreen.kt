package com.apkguardian.features.diagnostics

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.compatibility.DeviceInfo
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.SectionTitle

private fun yesNo(value: Boolean?, yes: String, no: String): String = when (value) {
    true -> yes
    false -> no
    null -> "No accesible"
}

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableStateOf(0) }
    val info = remember(refresh) { DeviceInfo.read() }

    DetailScaffold("Diagnóstico", onBack) {
        Text(
            "Lectura directa del sistema. Ningún valor es simulado.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        SectionTitle("Dispositivo")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow("Fabricante", info.manufacturer)
                InfoRow("Modelo", info.model)
                InfoRow("Versión de Android", info.androidRelease)
                InfoRow("Nivel de API", info.apiLevel.toString())
                InfoRow("Compatibilidad", if (info.isSupported) "Compatible (Android 10 o superior)" else "No compatible")
            }
        }

        SectionTitle("Administración")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(
                    "Administración de dispositivos",
                    yesNo(remember(refresh) { SystemChecks.isDevicePolicyAvailable(context) }, "Disponible", "No disponible"),
                )
                InfoRow(
                    "Device Owner",
                    yesNo(remember(refresh) { SystemChecks.isDeviceOwner(context) }, "Activo", "No activo"),
                )
                InfoRow(
                    "Administrador de dispositivo (esta app)",
                    yesNo(remember(refresh) { DevicePolicyController(context).isAdminActive() }, "Activo", "No activo"),
                )
            }
        }

        SectionTitle("Depuración")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(
                    "Opciones de desarrollador",
                    yesNo(remember(refresh) { SystemChecks.isDeveloperOptionsEnabled(context) }, "Habilitadas", "Deshabilitadas"),
                )
                InfoRow(
                    "Depuración USB",
                    yesNo(remember(refresh) { SystemChecks.isUsbDebuggingEnabled(context) }, "Habilitada", "Deshabilitada"),
                )
            }
        }

        SectionTitle("Batería")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow(
                    "Esta aplicación",
                    yesNo(
                        remember(refresh) { SystemChecks.isIgnoringBatteryOptimizations(context) },
                        "Sin optimización de batería",
                        "Sujeta a optimización del sistema",
                    ),
                )
                InfoRow(
                    "Gestión del fabricante",
                    if (SystemChecks.manufacturerMayLimitBackground(info.manufacturer))
                        "Posible limitación propia (no verificable)"
                    else "No verificada",
                )
            }
        }

        OutlinedButton(onClick = { refresh += 1 }, modifier = Modifier.fillMaxWidth()) {
            Text("Actualizar")
        }
    }
}
