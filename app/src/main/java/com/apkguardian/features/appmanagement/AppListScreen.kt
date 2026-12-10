@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.appmanagement

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.apkguardian.core.apps.AppEntry
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.InstallSource
import com.apkguardian.core.apps.RiskLevel
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.LetterAvatar
import com.apkguardian.ui.components.RiskBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class AppFilter(val label: String) {
    TODAS("Todas"),
    SIN_TIENDA("No son de una tienda"),
    RIESGO("Riesgo medio o alto"),
}

@Composable
fun AppListScreen(onBack: () -> Unit, onOpenApp: (String) -> Unit) {
    val context = LocalContext.current
    var includeSystem by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(AppFilter.TODAS) }
    var entries by remember { mutableStateOf<List<AppEntry>?>(null) }

    LaunchedEffect(includeSystem) {
        entries = null
        entries = withContext(Dispatchers.Default) { AppScanner.scanAll(context, includeSystem) }
    }

    val all = entries
    val shown = remember(all, query, filter) {
        all.orEmpty()
            .filter { e ->
                val text = query.trim()
                (text.isEmpty() ||
                    e.facts.label.contains(text, ignoreCase = true) ||
                    e.facts.packageName.contains(text, ignoreCase = true)) &&
                    when (filter) {
                        AppFilter.TODAS -> true
                        AppFilter.SIN_TIENDA -> !e.facts.source.isTrusted
                        AppFilter.RIESGO -> e.assessment.level == RiskLevel.ALTO || e.assessment.level == RiskLevel.MEDIO
                    }
            }
            .sortedWith(
                compareByDescending<AppEntry> { riskRank(it.assessment.level) }
                    .thenBy { it.facts.label.lowercase() }
            )
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Administrador de aplicaciones", fontWeight = FontWeight.SemiBold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.padding(padding),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar aplicación") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            item {
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppFilter.values().forEach { f ->
                        FilterChip(selected = filter == f, onClick = { filter = f }, label = { Text(f.label) })
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "Mostrar aplicaciones del sistema",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.weight(1f),
                    )
                    Switch(checked = includeSystem, onCheckedChange = { includeSystem = it })
                }
            }
            if (all == null) {
                item {
                    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                item {
                    val notStore = all.count { !it.facts.source.isTrusted }
                    val risky = all.count { it.assessment.level == RiskLevel.ALTO || it.assessment.level == RiskLevel.MEDIO }
                    Text(
                        "${all.size} aplicaciones · $notStore fuera de una tienda · $risky con riesgo medio o alto",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                items(shown, key = { it.facts.packageName }) { entry ->
                    AppRow(entry, onClick = { onOpenApp(entry.facts.packageName) })
                }
                if (shown.isEmpty()) {
                    item {
                        Text(
                            "No hay aplicaciones que coincidan.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}

private fun riskRank(level: RiskLevel): Int = when (level) {
    RiskLevel.ALTO -> 3
    RiskLevel.MEDIO -> 2
    RiskLevel.SIN_INFORMACION -> 1
    RiskLevel.BAJO -> 0
}

@Composable
private fun AppRow(entry: AppEntry, onClick: () -> Unit) {
    val facts = entry.facts
    GuardianCard(onClick = onClick) {
        Row(
            modifier = Modifier.padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            LetterAvatar(facts.label)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(facts.label, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    facts.packageName,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    facts.source.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (facts.source == InstallSource.GOOGLE_PLAY || facts.source == InstallSource.SISTEMA)
                        MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                )
                RiskBadge(entry.assessment.level)
            }
        }
    }
}
