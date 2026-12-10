package com.apkguardian.features.appmanagement

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import com.apkguardian.core.apps.AppFacts
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.PermissionCatalog
import com.apkguardian.core.apps.RiskAnalyzer
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.RiskBadge
import com.apkguardian.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

@Composable
fun AppDetailScreen(packageName: String, onBack: () -> Unit) {
    val context = LocalContext.current
    var facts by remember { mutableStateOf<AppFacts?>(null) }
    var loaded by remember { mutableStateOf(false) }

    LaunchedEffect(packageName) {
        facts = withContext(Dispatchers.Default) { AppScanner.details(context, packageName) }
        loaded = true
    }

    DetailScaffold(facts?.label ?: "Aplicación", onBack) {
        val f = facts
        when {
            !loaded -> CircularProgressIndicator()
            f == null -> Text(
                "Esta aplicación ya no está instalada.",
                style = MaterialTheme.typography.bodyMedium,
            )
            else -> AppDetailContent(f)
        }
    }
}

@Composable
private fun AppDetailContent(f: AppFacts) {
    val context = LocalContext.current
    val assessment = remember(f) { RiskAnalyzer.assess(f) }
    val formatter = DateFormat.getDateTimeInstance(DateFormat.MEDIUM, DateFormat.SHORT)

    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            RiskBadge(assessment.level)
            val concerns = assessment.indicators.filter { it.weight > 0 }
            val notes = assessment.indicators.filter { it.weight == 0 }
            if (concerns.isNotEmpty()) {
                SectionTitle("Indicios encontrados")
                BulletList(concerns.map { it.text })
            }
            if (notes.isNotEmpty()) BulletList(notes.map { it.text })
            Text(
                "Son indicios, no un veredicto: pedir permisos no convierte a una aplicación en malware.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }

    SectionTitle("Datos")
    GuardianCard {
        Column(Modifier.padding(horizontal = 16.dp)) {
            InfoRow("Paquete", f.packageName)
            InfoRow("Versión", "${f.versionName ?: "desconocida"} (${f.versionCode})")
            InfoRow("Origen", f.source.label)
            InfoRow("Instalador", f.installer ?: "No informado")
            if (f.initiator != null) InfoRow("Iniciada desde", f.initiator)
            InfoRow("Instalada", formatter.format(Date(f.firstInstall)))
            InfoRow("Última actualización", formatter.format(Date(f.lastUpdate)))
        }
    }

    SectionTitle("Firma (SHA-256)")
    GuardianCard {
        Column(Modifier.padding(16.dp)) {
            if (f.certSha256.isEmpty()) {
                Text("No disponible.", style = MaterialTheme.typography.bodyMedium)
            } else {
                SelectionContainer {
                    Text(
                        f.certSha256.first(),
                        style = MaterialTheme.typography.bodySmall,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }

    val sensitive = f.permissions.distinct().mapNotNull { PermissionCatalog.permission(it)?.description }
    val bindings = f.bindPermissions.mapNotNull { PermissionCatalog.binding(it)?.description }
    SectionTitle("Permisos sensibles")
    if (sensitive.isEmpty() && bindings.isEmpty()) {
        Text("No declara permisos sensibles del catálogo.", style = MaterialTheme.typography.bodyMedium)
    } else {
        BulletList(sensitive + bindings)
    }
    Text(
        "Permisos declarados en total: ${f.permissions.distinct().size}",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    OutlinedButton(
        onClick = { openAppSettings(context, f.packageName) },
        modifier = Modifier.fillMaxWidth(),
    ) { Text("Abrir ajustes de la aplicación") }
    Text(
        "Desde los ajustes del sistema puedes revisar sus permisos o desinstalarla.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
}

internal fun openAppSettings(context: Context, packageName: String) {
    try {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
        )
    } catch (e: Exception) {
        // Sin pantalla de ajustes disponible: no hay nada más que hacer.
    }
}
