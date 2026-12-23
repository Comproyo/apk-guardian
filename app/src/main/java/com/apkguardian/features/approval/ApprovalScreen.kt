package com.apkguardian.features.approval

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.apkguardian.core.apps.AppFacts
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.InstalledApp
import com.apkguardian.core.apps.RiskAnalyzer
import com.apkguardian.core.apps.RiskAssessment
import com.apkguardian.features.appmanagement.openAppSettings
import com.apkguardian.features.parental.ChildModeStore
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.LetterAvatar
import com.apkguardian.ui.components.RiskBadge
import com.apkguardian.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.util.Date

private class PendingEntry(val app: InstalledApp, val facts: AppFacts?, val assessment: RiskAssessment?)

@Composable
fun ApprovalScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ChildModeStore(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var entries by remember { mutableStateOf<List<PendingEntry>?>(null) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    LaunchedEffect(refresh) {
        entries = withContext(Dispatchers.Default) {
            ApprovalRepository.pending(context).map { app ->
                val facts = AppScanner.details(context, app.packageName)
                PendingEntry(app, facts, facts?.let { RiskAnalyzer.assess(it) })
            }
        }
    }

    DetailScaffold("Aprobar apps nuevas", onBack) {
        GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Cómo funciona",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                )
                BulletList(
                    listOf(
                        "Toda app nueva queda restringida: no aparece en el Modo infantil hasta que la apruebes.",
                        "No impide instalar: Android no permite que una app normal bloquee instalaciones.",
                        "Quien abra la app desde otro sitio (por ejemplo el botón «Abrir» de Google Play) aún puede usarla.",
                        "Para quitarla de verdad, toca «Revisar» y desinstálala desde los ajustes de Android.",
                    )
                )
            }
        }

        val list = entries
        if (list == null) {
            CircularProgressIndicator()
        } else if (list.isEmpty()) {
            GuardianCard {
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("No hay apps nuevas por aprobar", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Cuando se instale algo nuevo, aparecerá aquí. Activa «Avisar de cada app nueva» en Segundo plano y batería para saberlo al instante.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            SectionTitle("Esperan tu decisión (${list.size})")
            list.forEach { entry ->
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            LetterAvatar(entry.app.label)
                            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(entry.app.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    entry.app.packageName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    "Instalada ${formatter.format(Date(entry.app.firstInstall))}" +
                                        (entry.facts?.let { " · ${it.source.label}" } ?: ""),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        entry.assessment?.let { RiskBadge(it.level) }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            Button(
                                onClick = {
                                    scope.launch {
                                        store.setAllowed(entry.app.packageName, true)
                                        store.markReviewed(entry.app.packageName)
                                        refresh += 1
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Aprobar") }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        store.markReviewed(entry.app.packageName)
                                        refresh += 1
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Restringir") }
                        }
                        TextButton(onClick = { openAppSettings(context, entry.app.packageName) }) {
                            Text("Revisar o desinstalar")
                        }
                    }
                }
            }
        }
    }
}
