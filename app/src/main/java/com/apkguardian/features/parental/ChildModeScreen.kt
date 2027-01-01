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
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.schedule.Days
import com.apkguardian.core.schedule.PhoneNumber
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.core.schedule.TimeOfDay
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.web.PauseController
import com.apkguardian.core.web.WebProtectionState
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.LetterAvatar
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ChildModeScreen(auth: AuthRepository, onBack: () -> Unit, onCreatePin: () -> Unit, onOpenWeb: () -> Unit) {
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

    val schedules by store.schedules.collectAsState(initial = emptyList())
    val storedName by store.parentName.collectAsState(initial = "")
    val storedPhone by store.parentPhone.collectAsState(initial = "")
    val webRunning by WebProtectionState.running.collectAsState()
    val clock = rememberChildClock()
    var nameField by remember { mutableStateOf("") }
    var phoneField by remember { mutableStateOf("") }
    var contactMessage by remember { mutableStateOf<String?>(null) }
    var editing by remember { mutableStateOf<Schedule?>(null) }
    var creating by remember { mutableStateOf(false) }
    var askPinResume by remember { mutableStateOf(false) }
    LaunchedEffect(storedName, storedPhone) {
        nameField = storedName
        phoneField = storedPhone
    }

    if (creating || editing != null) {
        ScheduleEditorDialog(
            initial = editing,
            onDismiss = { creating = false; editing = null },
            onSave = { saved ->
                creating = false
                editing = null
                scope.launch {
                    val current = store.schedules.first()
                    val updated = if (current.any { it.id == saved.id }) current.map { if (it.id == saved.id) saved else it }
                    else current + saved
                    store.saveSchedules(updated)
                    PauseController.reload(context)
                }
            },
        )
    }
    if (askPinResume) {
        PinVerifyDialog(
            auth = auth,
            title = "Reanudar internet",
            onDismiss = { askPinResume = false },
            onVerified = { askPinResume = false; scope.launch { PauseController.resume(context) } },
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
                                "Combínalo con la protección contra desinstalación y con la aprobación de apps nuevas.",
                                "No usa accesibilidad ni se dibuja sobre otras apps.",
                            )
                        )
                    }
                }
            }
            item { SectionTitle("Contacto de los padres") }
            item {
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "Aparece como un botón «Llamar» en la pantalla infantil, también durante los horarios de descanso. " +
                                "Abre el marcador con el número escrito: no se llama hasta que se toque llamar.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        OutlinedTextField(
                            value = nameField,
                            onValueChange = { nameField = it.take(30) },
                            label = { Text("Nombre (por ejemplo, Mamá)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = phoneField,
                            onValueChange = { phoneField = it.take(20) },
                            label = { Text("Teléfono") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    val clean = PhoneNumber.clean(phoneField)
                                    if (phoneField.isNotBlank() && clean == null) {
                                        contactMessage = "Ese teléfono no parece válido. Usa de 5 a 15 dígitos, con «+» al inicio si lleva código de país."
                                    } else {
                                        scope.launch {
                                            store.setParentContact(nameField, clean.orEmpty())
                                            contactMessage = if (clean == null) "Contacto quitado." else "Contacto guardado."
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Guardar") }
                            OutlinedButton(
                                onClick = {
                                    scope.launch {
                                        store.setParentContact("", "")
                                        contactMessage = "Contacto quitado."
                                    }
                                },
                                modifier = Modifier.weight(1f),
                            ) { Text("Quitar") }
                        }
                        if (contactMessage != null) {
                            Text(contactMessage.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            item { SectionTitle("Horarios de descanso") }
            item {
                Text(
                    "Durante un horario, la pantalla infantil no muestra aplicaciones (solo el botón de llamada) y, si lo eliges, internet se pausa.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            items(schedules, key = { it.id }) { schedule ->
                ScheduleCard(
                    schedule = schedule,
                    onToggle = { on ->
                        scope.launch {
                            store.saveSchedules(store.schedules.first().map { if (it.id == schedule.id) it.copy(enabled = on) else it })
                            PauseController.reload(context)
                        }
                    },
                    onEdit = { editing = schedule },
                    onDelete = {
                        scope.launch {
                            store.saveSchedules(store.schedules.first().filter { it.id != schedule.id })
                            PauseController.reload(context)
                        }
                    },
                )
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { creating = true }, modifier = Modifier.weight(1f)) { Text("Nuevo horario") }
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                val night = Schedule(
                                    id = System.currentTimeMillis().toString(36), name = "Descanso nocturno",
                                    daysMask = Days.ALL, startMinute = 22 * 60, endMinute = 6 * 60,
                                    pauseInternet = true, enabled = true,
                                )
                                store.saveSchedules(store.schedules.first() + night)
                                PauseController.reload(context)
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text("Descanso nocturno") }
                }
            }

            item { SectionTitle("Pausa de internet") }
            item {
                GuardianCard {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            if (clock.pause.active) "Internet en pausa. ${describePause(clock.pause)}" else "Internet funciona con normalidad.",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (clock.pause.active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            "Bloquea los nombres de todos los sitios, salvo los que permitas en Protección web. " +
                                "Una app con una conexión ya abierta puede seguir un rato, y un «DNS privado» fijo o la VPN de otra app lo saltan.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (!webRunning) {
                            Text(
                                "La protección web está apagada: la pausa y los horarios con pausa de internet no tendrán efecto hasta encenderla.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            OutlinedButton(onClick = onOpenWeb, modifier = Modifier.fillMaxWidth()) { Text("Ir a Protección web") }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(30 to "30 min", 60 to "1 hora", 120 to "2 horas").forEach { (minutes, label) ->
                                Button(
                                    onClick = { scope.launch { PauseController.pauseFor(context, minutes) } },
                                    enabled = webRunning,
                                    modifier = Modifier.weight(1f),
                                ) { Text(label, maxLines = 1) }
                            }
                        }
                        OutlinedButton(
                            onClick = {
                                if (authState.hasPin) askPinResume = true
                                else scope.launch { PauseController.resume(context) }
                            },
                            enabled = clock.pause.manualUntilMillis != null,
                            modifier = Modifier.fillMaxWidth(),
                        ) { Text("Reanudar ahora") }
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

@Composable
private fun ScheduleCard(schedule: Schedule, onToggle: (Boolean) -> Unit, onEdit: () -> Unit, onDelete: () -> Unit) {
    GuardianCard {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(schedule.name, style = MaterialTheme.typography.titleSmall)
                    Text(
                        "${Days.describe(schedule.daysMask)} · ${TimeOfDay.format(schedule.startMinute)} a ${TimeOfDay.format(schedule.endMinute)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (schedule.pauseInternet) {
                        Text("Pausa también internet", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                    }
                }
                Switch(checked = schedule.enabled, onCheckedChange = onToggle)
            }
            Row {
                TextButton(onClick = onEdit) { Text("Editar") }
                TextButton(onClick = onDelete) { Text("Eliminar") }
            }
        }
    }
}
