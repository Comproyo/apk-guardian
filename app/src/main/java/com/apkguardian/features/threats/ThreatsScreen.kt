package com.apkguardian.features.threats

import android.content.Intent
import android.net.Uri
import android.text.format.Formatter
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.apkguardian.core.apps.PermissionCatalog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.RiskSummaryCard
import com.apkguardian.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ThreatsScreen(onBack: () -> Unit, onOpenApps: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<ThreatResult?>(null) }
    var error by remember { mutableStateOf<String?>(null) }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            error = null
            result = null
            scope.launch {
                val outcome = withContext(Dispatchers.IO) { ApkInspector.inspect(context, uri) }
                when (outcome) {
                    is InspectOutcome.Ok -> result = outcome.result
                    is InspectOutcome.Fail -> error = outcome.message
                }
                busy = false
            }
        }
    }

    DetailScaffold("Análisis de amenazas", onBack) {
        Text(
            "Elige un archivo APK para revisarlo antes de instalarlo. Se lee su información sin ejecutarlo y no sale del teléfono.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = { picker.launch(arrayOf("*/*")) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Elegir archivo APK") }

        if (busy) CircularProgressIndicator()
        if (error != null) {
            Text(error.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }

        val r = result
        if (r != null) {
            RiskSummaryCard(r.assessment)

            SectionTitle("Archivo")
            GuardianCard {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    InfoRow("Nombre", r.fileName)
                    InfoRow("Tamaño", Formatter.formatShortFileSize(context, r.sizeBytes))
                    InfoRow("Aplicación", r.facts.label)
                    InfoRow("Paquete", r.facts.packageName)
                    InfoRow("Versión", "${r.facts.versionName ?: "desconocida"} (${r.facts.versionCode})")
                    InfoRow(
                        "Ya instalada",
                        when (r.sameSignatureAsInstalled) {
                            null -> "No, o no se pudo comparar"
                            true -> "Sí, con la misma firma"
                            false -> "Sí, pero con firma distinta"
                        },
                    )
                }
            }

            SectionTitle("SHA-256 del archivo")
            GuardianCard {
                Column(Modifier.padding(16.dp)) {
                    SelectionContainer {
                        Text(r.sha256, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace)
                    }
                }
            }

            val sensitive = r.facts.permissions.distinct().mapNotNull { PermissionCatalog.permission(it)?.description } +
                r.facts.bindPermissions.mapNotNull { PermissionCatalog.binding(it)?.description }
            SectionTitle("Permisos sensibles")
            if (sensitive.isEmpty()) {
                Text("No declara permisos sensibles del catálogo.", style = MaterialTheme.typography.bodyMedium)
            } else {
                BulletList(sensitive)
            }

            OutlinedButton(
                onClick = {
                    try {
                        context.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://www.virustotal.com/gui/file/${r.sha256}"))
                        )
                    } catch (e: Exception) { }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Buscar este hash en VirusTotal") }
            Text(
                "Se abre en tu navegador y solo se envía el hash, nunca el archivo. Si VirusTotal no lo conoce, no significa que sea seguro.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        SectionTitle("Aplicaciones ya instaladas")
        OutlinedButton(onClick = onOpenApps, modifier = Modifier.fillMaxWidth()) {
            Text("Revisar aplicaciones instaladas")
        }
    }
}
