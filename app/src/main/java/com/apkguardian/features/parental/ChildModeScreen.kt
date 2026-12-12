@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.parental

import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.LetterAvatar
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChildModeScreen(auth: AuthRepository, onBack: () -> Unit, onCreatePin: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { ChildModeStore(context) }
    val allowed by store.allowed.collectAsState(initial = emptySet())
    val authState by auth.state.collectAsState(initial = AuthState())
    var refresh by remember { mutableIntStateOf(0) }
    var apps by remember { mutableStateOf<List<LaunchableApp>?>(null) }
    var query by remember { mutableStateOf("") }
    var askPin by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    val homeActive = remember(refresh) { isChildHomeActive(context) }
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { refresh += 1 }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.Default) { LaunchableApps.list(context) }
    }

    fun activate() {
        val intent = requestChildHomeIntent(context)
        if (intent == null) {
            message = "Este teléfono no permite elegir la pantalla de inicio desde la app. Hazlo en Ajustes > Aplicaciones > Aplicaciones predeterminadas > Aplicación de inicio."
        } else {
            launcher.launch(intent)
        }
    }

    if (askPin) {
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar modo infantil",
            onDismiss = { askPin = false },
            onVerified = {
                askPin = false
                try {
                    context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS))
                } catch (e: Exception) {
                    message = "Abre Ajustes > Aplicaciones > Aplicaciones predeterminadas y elige tu pantalla de inicio de siempre."
                }
            },
        )
    }

    val all = apps
    val shown = remember(all, query) {
        all.orEmpty().filter { query.isBlank() || it.label.contains(query.trim(), ignoreCase = true) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text("Modo infantil", fontWeight = FontWeight.SemiBold) },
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
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Pantalla de inicio infantil", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Reemplaza la pantalla de inicio por una que muestra solo las apps que elijas. Funciona con todas tus cuentas puestas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        StatusBadge(if (homeActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
                        when {
                            !authState.hasPin -> Button(onClick = onCreatePin, modifier = Modifier.fillMaxWidth()) {
                                Text("Crear PIN para usar el modo infantil")
                            }
                            homeActive -> OutlinedButton(onClick = { askPin = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("Desactivar (pide tu PIN)")
                            }
                            else -> Button(onClick = { activate() }, modifier = Modifier.fillMaxWidth()) {
                                Text("Activar modo infantil")
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                try {
                                    context.startActivity(Intent(context, KidsHomeActivity::class.java))
                                } catch (e: Exception) {
                                    message = "No se pudo abrir la vista previa."
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Ver cómo se verá") }
                        if (message != null) {
                            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
            item {
                GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            "Qué hace y qué no",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        BulletList(
                            listOf(
                                "Solo se ven las apps permitidas; el botón «Padres» exige tu PIN.",
                                "No bloquea Ajustes desde el panel de notificaciones, ni impide instalar apps.",
                                "Combínalo con la opción 2 de Administración avanzada, o con Device Owner para un bloqueo real.",
                                "No usa accesibilidad ni se dibuja sobre otras apps.",
                            )
                        )
                    }
                }
            }
            item { SectionTitle("Apps permitidas (${allowed.size})") }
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
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { scope.launch { store.setAll(all.orEmpty().map { it.packageName }.toSet()) } },
                        modifier = Modifier.weight(1f),
                    ) { Text("Permitir todas") }
                    OutlinedButton(
                        onClick = { scope.launch { store.setAll(emptySet()) } },
                        modifier = Modifier.weight(1f),
                    ) { Text("Quitar todas") }
                }
            }
            if (all == null) {
                item {
                    Row(Modifier.fillMaxWidth().padding(24.dp), horizontalArrangement = Arrangement.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                items(shown, key = { it.packageName }) { app ->
                    GuardianCard {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            LetterAvatar(app.label, size = 36)
                            Column(Modifier.weight(1f)) {
                                Text(app.label, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    if (app.packageName in allowed) "Permitida" else "Restringida",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (app.packageName in allowed) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Switch(
                                checked = app.packageName in allowed,
                                onCheckedChange = { on -> scope.launch { store.setAllowed(app.packageName, on) } },
                            )
                        }
                    }
                }
                item { Row(Modifier.height(8.dp)) { } }
            }
        }
    }
}
