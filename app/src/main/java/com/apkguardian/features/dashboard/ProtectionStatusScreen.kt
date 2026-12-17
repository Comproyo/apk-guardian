@file:OptIn(ExperimentalMaterial3Api::class)

package com.apkguardian.features.dashboard

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.features.approval.ApprovalRepository
import com.apkguardian.core.preferences.AppPreferences
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge

@Composable
fun ProtectionStatusScreen(auth: AuthRepository, onBack: () -> Unit, onOpen: (String) -> Unit) {
    val context = LocalContext.current
    val authState by auth.state.collectAsState(initial = AuthState())
    val log = remember { SecurityEventLog(context) }
    val lastRealtime: Long? by log.lastRealtime.collectAsState(initial = null)
    val lastBackground: Long? by log.lastBackgroundRun.collectAsState(initial = null)
    val periodicEnabled by remember { AppPreferences(context) }.periodicEnabled.collectAsState(initial = true)
    var pending by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { pending = ApprovalRepository.pending(context).size }
    val items = buildProtectionItems(
        context, authState, lastRealtime != null, 0, {}, null,
        BackgroundInfo(periodicEnabled, lastBackground), pending,
    )

    DetailScaffold("Estado de protección", onBack) {
        items.forEach { item ->
            GuardianCard(onClick = { onOpen(item.route) }) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(item.title, style = MaterialTheme.typography.titleSmall)
                    Text(
                        item.detail,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    StatusBadge(item.status)
                }
            }
        }
        SectionTitle("Significado de los estados")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Legend(ProtectionStatus.ACTIVADA, "Verificada y funcionando.")
                Legend(ProtectionStatus.REQUIERE_DEVICE_OWNER, "Android solo la permite con administración avanzada.")
                Legend(ProtectionStatus.REQUIERE_AUTORIZACION, "Falta un permiso que debes conceder.")
                Legend(ProtectionStatus.LIMITADA_FABRICANTE, "El fabricante restringe su funcionamiento.")
                Legend(ProtectionStatus.NO_VERIFICADA, "Aún no hay forma de comprobarla.")
                Legend(ProtectionStatus.DESACTIVADA, "Existe, pero está apagada.")
                Legend(ProtectionStatus.NO_DISPONIBLE, "Este dispositivo no la ofrece.")
            }
        }
    }
}

@Composable
private fun Legend(status: ProtectionStatus, text: String) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        StatusBadge(status)
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
