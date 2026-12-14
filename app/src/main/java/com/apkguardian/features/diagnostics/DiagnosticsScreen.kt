package com.apkguardian.features.diagnostics

import android.content.Intent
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.DiagnosticsCollector
import com.apkguardian.core.compatibility.DiagnosticsFormatter
import com.apkguardian.core.compatibility.DiagnosticsResult
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun DiagnosticsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var refresh by remember { mutableIntStateOf(0) }
    var result by remember { mutableStateOf<DiagnosticsResult?>(null) }

    LaunchedEffect(refresh) {
        result = null
        result = withContext(Dispatchers.Default) { DiagnosticsCollector.collect(context) }
    }

    fun share(r: DiagnosticsResult) {
        val text = DiagnosticsFormatter.report(
            appVersion = r.appVersion,
            generatedAt = DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date()),
            device = r.device,
            items = r.items,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "Diagnóstico de APK Guardian")
            putExtra(Intent.EXTRA_TEXT, text)
        }
        try {
            context.startActivity(Intent.createChooser(send, "Compartir diagnóstico"))
        } catch (e: Exception) { }
    }

    DetailScaffold("Diagnóstico", onBack) {
        Text(
            "Lectura directa del sistema. Ningún valor es simulado y el informe no incluye tu PIN ni tus cuentas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        val r = result
        if (r == null) {
            CircularProgressIndicator()
        } else {
            SectionTitle("Dispositivo")
            GuardianCard {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    InfoRow("Versión de APK Guardian", r.appVersion)
                    r.device.forEach { (label, value) -> InfoRow(label, value) }
                }
            }

            SectionTitle("Funciones")
            r.items.forEach { item ->
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(item.name, style = MaterialTheme.typography.titleSmall)
                        Text(
                            item.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StatusBadge(item.status)
                    }
                }
            }

            Button(onClick = { share(r) }, modifier = Modifier.fillMaxWidth()) { Text("Compartir informe") }
        }
        OutlinedButton(onClick = { refresh += 1 }, modifier = Modifier.fillMaxWidth()) { Text("Actualizar") }
    }
}
