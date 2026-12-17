package com.apkguardian.features.playstore

import android.os.UserManager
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.apps.AppEntry
import com.apkguardian.core.apps.AppFacts
import com.apkguardian.core.apps.AppScanner
import com.apkguardian.core.apps.InstallSource
import com.apkguardian.core.apps.InstallSourceClassifier
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.compatibility.SystemChecks
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.InfoRow
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun PlayStoreScreen(onBack: () -> Unit, onOpenApps: () -> Unit, onOpenAdmin: () -> Unit, onOpenApproval: () -> Unit) {
    val context = LocalContext.current
    var entries by remember { mutableStateOf<List<AppEntry>?>(null) }
    var play by remember { mutableStateOf<AppFacts?>(null) }
    val dpc = remember { DevicePolicyController(context) }
    val blockStatus = remember {
        when {
            !dpc.isDeviceOwner() -> ProtectionStatus.REQUIERE_DEVICE_OWNER
            dpc.hasRestriction(UserManager.DISALLOW_INSTALL_APPS) -> ProtectionStatus.ACTIVADA
            else -> ProtectionStatus.DESACTIVADA
        }
    }

    LaunchedEffect(Unit) {
        withContext(Dispatchers.Default) {
            play = AppScanner.details(context, InstallSourceClassifier.PLAY_STORE)
            entries = AppScanner.scanAll(context, includeSystem = false)
        }
    }

    DetailScaffold("Control de Play Store", onBack) {
        Text(
            "Las instalaciones de Google Play se controlan dentro de Google Play o con Family Link. APK Guardian no puede bloquearlas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        StatusCard(
            title = "Bloqueo de instalaciones de Play Store",
            detail = "Requiere Device Owner (bloqueo «todas las instalaciones»). Sin él, usa los controles parentales de Google Play que se explican abajo.",
            status = blockStatus,
        )
        OutlinedButton(onClick = onOpenAdmin, modifier = Modifier.fillMaxWidth()) {
            Text("Abrir administración avanzada")
        }
        StatusCard(
            title = "Google Play Protect",
            detail = "Android no entrega a las apps el estado de Play Protect. Compruébalo en Play Store > tu perfil > Play Protect.",
            status = ProtectionStatus.NO_VERIFICADA,
        )

        SectionTitle("Lo que sí puedes hacer hoy")
        BulletList(
            listOf(
                "Android no permite que una app normal impida una instalación de Google Play. Solo Device Owner, o los controles parentales de Google Play y Family Link, lo logran.",
                "Aprobación de apps nuevas: toda app nueva queda restringida (oculta) en el Modo infantil hasta que la apruebes.",
                "Aviso al instante de cada instalación: activa «Avisar de cada app nueva» en Segundo plano y batería.",
                "Controles parentales o Family Link: exigen aprobación antes de instalar (guía más abajo).",
            )
        )
        Button(onClick = onOpenApproval, modifier = Modifier.fillMaxWidth()) { Text("Aprobar apps nuevas") }

        SectionTitle("Estado en este teléfono")
        val list = entries
        if (list == null) {
            CircularProgressIndicator()
        } else {
            val fromPlay = list.count { it.facts.source == InstallSource.GOOGLE_PLAY }
            val others = list.size - fromPlay
            GuardianCard {
                Column(Modifier.padding(horizontal = 16.dp)) {
                    InfoRow("Google Play instalada", if (play != null) "Sí" else "No")
                    InfoRow("Versión de Google Play", play?.versionName ?: "No disponible")
                    InfoRow("Apps instaladas desde Google Play", fromPlay.toString())
                    InfoRow("Apps de otro origen", others.toString())
                }
            }
            OutlinedButton(onClick = onOpenApps, modifier = Modifier.fillMaxWidth()) {
                Text("Ver aplicaciones y su origen")
            }
        }

        val launch = remember { context.packageManager.getLaunchIntentForPackage(InstallSourceClassifier.PLAY_STORE) }
        if (launch != null) {
            Button(
                onClick = {
                    try { context.startActivity(launch) } catch (e: Exception) { }
                },
                modifier = Modifier.fillMaxWidth(),
            ) { Text("Abrir Google Play") }
        }

        SectionTitle("Cómo configurar los controles parentales")
        BulletList(
            listOf(
                "Abre Google Play, toca tu foto de perfil y entra a Ajustes > Familia > Controles parentales.",
                "Actívalos y crea un PIN de Google Play. Es distinto al PIN de APK Guardian.",
                "Elige la clasificación por edad permitida para aplicaciones y juegos.",
                "En Ajustes > Autenticación, exige verificación para las compras.",
                "Para niños, Family Link permite aprobar o rechazar cada instalación desde tu teléfono.",
            )
        )
        Text(
            "Los nombres de los menús pueden variar según la versión de Google Play.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
