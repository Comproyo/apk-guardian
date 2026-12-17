@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.StatusGroup
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.administration.rememberAdminToggles
import com.apkguardian.features.approval.ApprovalRepository
import com.apkguardian.features.authentication.rememberRequirePinToggle
import com.apkguardian.navigation.Routes
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.Reveal
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import com.apkguardian.ui.components.TabScreen

@Composable
fun DashboardScreen(auth: AuthRepository, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val authState by auth.state.collectAsState(initial = AuthState())
    val toggle = rememberRequirePinToggle(auth, authState, onNeedCreatePin = { onOpen(Routes.PIN_CREATE) })
    val log = remember { SecurityEventLog(context) }
    val lastRealtime: Long? by log.lastRealtime.collectAsState(initial = null)
    val dp = remember { DevicePolicyController(context) }
    var refresh by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf<String?>(null) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { refresh += 1 }
    val adminToggles = rememberAdminToggles(
        auth = auth, dp = dp, hasPin = authState.hasPin,
        onNeedPin = { onOpen(Routes.PIN_CREATE) },
        onChanged = { refresh += 1 },
        onMessage = { message = it },
    )
    val lastBackground: Long? by log.lastBackgroundRun.collectAsState(initial = null)
    val periodicEnabled by remember { AppPreferences(context) }.periodicEnabled.collectAsState(initial = true)
    var pending by remember { mutableIntStateOf(0) }
    LaunchedEffect(refresh) { pending = ApprovalRepository.pending(context).size }
    val items = buildProtectionItems(
        context, authState, lastRealtime != null, refresh, toggle, adminToggles,
        BackgroundInfo(periodicEnabled, lastBackground), pending,
    )
    // Lo que Android solo permite con Device Owner se agrupa aparte para no llenar el panel de avisos.
    val ownerOnly = items.filter { it.status == ProtectionStatus.REQUIERE_DEVICE_OWNER }
    val main = items.filter { it.status != ProtectionStatus.REQUIERE_DEVICE_OWNER }
    var showOwnerOnly by remember { mutableStateOf(false) }
    val active = main.count { it.status.group == StatusGroup.ACTIVA }
    val limited = main.count { it.status.group == StatusGroup.LIMITADA }
    val inactive = main.count { it.status.group == StatusGroup.INACTIVA }

    TabScreen("Panel principal") {
        Reveal(0) { GuardianCard(containerColor = MaterialTheme.colorScheme.primary) {
            Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(
                    Icons.Default.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp),
                )
                Text(
                    if (active == 0) "Sin protecciones activas"
                    else if (active == 1) "1 protección activa" else "$active protecciones activas",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                    "Las protecciones se habilitan por etapas. Este panel solo muestra estados verificados.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            }
        } }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Counter(active, "Activas", Icons.Default.CheckCircle, Modifier.weight(1f))
            Counter(limited, "Limitadas", Icons.Default.Warning, Modifier.weight(1f))
            Counter(inactive, "Sin activar", Icons.Default.Info, Modifier.weight(1f))
        }

        SectionTitle("Protecciones")
        main.forEach { item -> ProtectionRow(item, onOpen) }

        if (ownerOnly.isNotEmpty()) {
            OutlinedButton(
                onClick = { showOwnerOnly = !showOwnerOnly },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    if (showOwnerOnly) "Ocultar las que requieren Device Owner"
                    else "Ver las ${ownerOnly.size} que requieren Device Owner"
                )
            }
            AnimatedVisibility(
                visible = showOwnerOnly,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        "Android solo permite estas protecciones con Device Owner, que hoy no está activo. " +
                            "Mientras tanto, usa la aprobación de apps nuevas y el Modo infantil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    ownerOnly.forEach { item -> ProtectionRow(item, onOpen) }
                }
            }
        }

        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        OutlinedButton(
            onClick = { onOpen(Routes.PROTECTION_STATUS) },
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Ver estado detallado") }
    }
}

@Composable
private fun Counter(value: Int, label: String, icon: ImageVector, modifier: Modifier) {
    GuardianCard(modifier = modifier) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(value.toString(), style = MaterialTheme.typography.headlineSmall)
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun ProtectionRow(item: ProtectionItem, onOpen: (String) -> Unit) {
    GuardianCard(onClick = { onOpen(item.route) }) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(item.title, style = MaterialTheme.typography.titleSmall)
                Text(
                    item.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(4.dp))
                StatusBadge(item.status)
            }
            if (item.toggle != null) {
                Switch(checked = item.toggle.checked, onCheckedChange = item.toggle.onChange)
            } else {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
