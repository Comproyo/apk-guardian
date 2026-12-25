package com.apkguardian.features.background

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.background.BackgroundScheduler
import com.apkguardian.core.background.BackgroundStatus
import com.apkguardian.core.background.BatteryGuide
import com.apkguardian.core.background.Notifier
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.core.realtime.RealtimeController
import com.apkguardian.core.realtime.RealtimeWatcher
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.NumberedList
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.launch

@Composable
fun BackgroundScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { AppPreferences(context) }
    val log = remember { SecurityEventLog(context) }
    val periodic by prefs.periodicEnabled.collectAsState(initial = true)
    val realtimeWatch by prefs.realtimeWatch.collectAsState(initial = false)
    val realtimeActive by RealtimeWatcher.active.collectAsState()
    val notifyNew by prefs.notifyNewApps.collectAsState(initial = false)
    val notificationsOn by prefs.notificationsEnabled.collectAsState(initial = false)
    val lastRun: Long? by log.lastBackgroundRun.collectAsState(initial = null)
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }

    val manufacturer = remember { Build.MANUFACTURER.orEmpty() }
    val aggressive = remember { SystemChecks.manufacturerMayLimitBackground(manufacturer) }
    val ignoring = remember(refresh) { SystemChecks.isIgnoringBatteryOptimizations(context) }
    val canNotify = remember(refresh, notificationsOn) { Notifier.canNotify(context) }
    val evaluation = BackgroundStatus.evaluate(periodic, lastRun, System.currentTimeMillis(), aggressive, ignoring)

    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        scope.launch { prefs.setNotificationsEnabled(granted) }
        message = if (granted) "Avisos activados." else "Android no concedió el permiso de avisos."
        refresh += 1
    }

    fun openSettings(action: String, withPackage: Boolean = false) {
        try {
            val intent = Intent(action)
            if (withPackage) intent.data = Uri.parse("package:${context.packageName}")
            context.startActivity(intent)
        } catch (e: Exception) {
            message = "Este teléfono no ofrece esa pantalla. Búscala en Ajustes > Aplicaciones > APK Guardian."
        }
    }

    DetailScaffold("Segundo plano y batería", onBack) {
        Text(
            "APK Guardian no usa un servicio permanente. Una revisión corta cada hora vigila aplicaciones nuevas, la depuración USB y el administrador.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Revisión periódica", style = MaterialTheme.typography.titleSmall)
                        Text(
                            evaluation.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = periodic,
                        onCheckedChange = { on ->
                            scope.launch { prefs.setPeriodicEnabled(on) }
                            if (on) BackgroundScheduler.schedule(context) else BackgroundScheduler.cancel(context)
                        },
                    )
                }
                StatusBadge(evaluation.status)
                OutlinedButton(
                    onClick = {
                        BackgroundScheduler.runNow(context)
                        message = "Revisión pedida. En unos segundos el estado se actualiza."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Revisar ahora") }
            }
        }

        SectionTitle("Avisos")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Avisos de seguridad", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Solo para lo importante: una app de riesgo alto, la depuración USB encendida o el administrador desactivado.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = notificationsOn && canNotify,
                        onCheckedChange = { on ->
                            if (!on) {
                                scope.launch { prefs.setNotificationsEnabled(false) }
                            } else if (Build.VERSION.SDK_INT >= 33 && !Notifier.canNotify(context)) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                scope.launch { prefs.setNotificationsEnabled(true) }
                            }
                        },
                    )
                }
                if (notificationsOn && !canNotify) {
                    Text(
                        "Los avisos están bloqueados en los ajustes de Android.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(
                        onClick = {
                            try {
                                context.startActivity(
                                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                        .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                )
                            } catch (e: Exception) { }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("Abrir ajustes de avisos") }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Avisar de cada app nueva", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Te avisa al instante de cualquier instalación para que la apruebes o la restrinjas.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = notifyNew && notificationsOn,
                        enabled = notificationsOn && canNotify,
                        onCheckedChange = { on -> scope.launch { prefs.setNotifyNewApps(on) } },
                    )
                }
                OutlinedButton(
                    onClick = {
                        message = if (Notifier.sendTest(context)) "Aviso de prueba enviado."
                        else "No hay permiso para mostrar avisos."
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Enviar aviso de prueba") }
            }
        }

        SectionTitle("Aviso en tiempo real")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Vigilar instalaciones al instante", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "Android no entrega el aviso de «app instalada» a una app dormida. Para recibirlo al instante, APK Guardian mantiene un servicio ligero con una notificación fija y silenciosa.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = realtimeWatch,
                        onCheckedChange = { on ->
                            scope.launch { prefs.setRealtimeWatch(on) }
                            if (on) {
                                if (!RealtimeController.start(context)) message = "Android no permitió iniciarlo ahora. Inténtalo con la app abierta."
                            } else {
                                RealtimeController.stop(context)
                            }
                        },
                    )
                }
                StatusBadge(if (realtimeActive) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
                Text(
                    if (realtimeActive) "Activo ahora mismo: cada instalación se detecta al instante."
                    else "Apagado. Mientras la protección web esté encendida o la app esté abierta, también se escucha en vivo.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionTitle("Batería")
        GuardianCard {
            Column(Modifier.padding(horizontal = 16.dp)) {
                InfoRow("Fabricante", manufacturer.ifBlank { "Desconocido" })
                InfoRow(
                    "Optimización de batería",
                    when (ignoring) { true -> "Sin restricciones"; false -> "Optimizada por el sistema"; null -> "No accesible" },
                )
            }
        }
        OutlinedButton(
            onClick = { openSettings(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir optimización de batería") }
        OutlinedButton(
            onClick = { openSettings(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, withPackage = true) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir ajustes de APK Guardian") }

        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Guía para ${BatteryGuide.titleFor(manufacturer)}", style = MaterialTheme.typography.titleSmall)
                NumberedList(BatteryGuide.stepsFor(manufacturer))
                Text(
                    "Los nombres de los menús pueden variar según la versión de tu teléfono.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        SectionTitle("Protección web y reinicios")
        BulletList(
            listOf(
                "Si reinicias el teléfono, APK Guardian reprograma la revisión y reactiva la protección web si la tenías encendida.",
                "Para que Android mantenga la VPN siempre activa, usa «VPN siempre activada» en los ajustes de VPN.",
            )
        )
        OutlinedButton(
            onClick = { openSettings(Settings.ACTION_VPN_SETTINGS) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Abrir ajustes de VPN") }

        SectionTitle("Límites de Android")
        BulletList(
            listOf(
                "En reposo profundo (Doze) y con ahorro de batería, Android puede retrasar la revisión varias horas.",
                "El intervalo mínimo de las tareas periódicas es de 15 minutos; aquí se usa 1 hora para gastar menos.",
                "Algunos fabricantes cierran apps en segundo plano aunque el sistema lo permita: por eso la guía de arriba.",
                "Si Android detiene la app a la fuerza desde Ajustes, no se ejecuta nada hasta que la abras otra vez.",
                "La revisión no usa internet y se salta cuando la batería está baja.",
            )
        )

        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
