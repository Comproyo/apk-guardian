package com.apkguardian.features.webprotection

import android.app.Activity
import android.content.Intent
import android.net.VpnService
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.compatibility.ProtectionStatus
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.web.BlocklistManager
import com.apkguardian.core.web.ListParser
import com.apkguardian.core.web.ListSource
import com.apkguardian.core.web.SourceInfo
import com.apkguardian.core.web.WebProtectionService
import com.apkguardian.core.web.WebProtectionState
import com.apkguardian.core.web.WebProtectionStore
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.features.parental.describePause
import com.apkguardian.features.parental.rememberChildClock
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle
import com.apkguardian.ui.components.StatusBadge
import kotlinx.coroutines.launch
import java.text.DateFormat
import java.util.Date

@Composable
fun WebProtectionScreen(auth: AuthRepository, onBack: () -> Unit, onCreatePin: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { WebProtectionStore(context) }
    val authState by auth.state.collectAsState(initial = AuthState())
    val running by WebProtectionState.running.collectAsState()
    val blockedCount by WebProtectionState.blockedCount.collectAsState()
    val recent by WebProtectionState.recent.collectAsState()
    val userBlocked by store.userBlocked.collectAsState(initial = emptySet())
    val userAllowed by store.userAllowed.collectAsState(initial = emptySet())
    val enabledSources by store.enabledSources.collectAsState(initial = emptySet())
    val pauseAllowed by store.pauseAllowed.collectAsState(initial = emptySet())
    val clock = rememberChildClock()
    val lastRestore by store.lastRestore.collectAsState(initial = null)
    val alwaysOn by WebProtectionState.alwaysOn.collectAsState()
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }

    var message by remember { mutableStateOf<String?>(null) }
    var updating by remember { mutableStateOf<String?>(null) }
    var askPinOff by remember { mutableStateOf(false) }

    fun startProtection() {
        context.startService(Intent(context, WebProtectionService::class.java))
        scope.launch { store.setWantsOn(true) }
    }

    fun stopProtection() {
        context.stopService(Intent(context, WebProtectionService::class.java))
        scope.launch { store.setWantsOn(false) }
    }

    fun reloadLists() {
        if (running) {
            context.startService(
                Intent(context, WebProtectionService::class.java).setAction(WebProtectionService.ACTION_RELOAD)
            )
        }
    }

    val vpnLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) startProtection()
        else message = "Android no concedió el permiso de VPN, así que la protección sigue apagada."
    }

    fun enable() {
        val intent = try {
            VpnService.prepare(context)
        } catch (e: Exception) {
            null
        }
        if (intent != null) vpnLauncher.launch(intent) else startProtection()
    }

    fun update(source: ListSource) {
        scope.launch {
            updating = source.id
            val result = BlocklistManager.download(context, source)
            result.onSuccess { count ->
                store.recordUpdate(source.id, count)
                reloadLists()
                message = "${source.title}: $count dominios descargados."
            }
            result.onFailure { error ->
                message = "No se pudo actualizar ${source.title}: ${error.message ?: "sin conexión"}"
            }
            updating = null
        }
    }

    fun addDomain(blocked: Boolean, raw: String): Boolean {
        val domain = ListParser.cleanInput(raw)
        if (!ListParser.isValidDomain(domain)) {
            message = "«$raw» no es un dominio válido. Ejemplo: sitio-malo.com"
            return false
        }
        scope.launch {
            store.addUserDomain(blocked, domain)
            reloadLists()
            message = "$domain agregado a la lista ${if (blocked) "negra" else "blanca"}."
        }
        return true
    }

    fun addPauseDomain(raw: String): Boolean {
        val domain = ListParser.cleanInput(raw)
        if (!ListParser.isValidDomain(domain)) {
            message = "«$raw» no es un dominio válido. Ejemplo: whatsapp.net"
            return false
        }
        scope.launch {
            store.addPauseAllowed(domain)
            reloadLists()
            message = "$domain seguirá funcionando durante la pausa de internet."
        }
        return true
    }

    fun removeDomain(blocked: Boolean, domain: String) {
        scope.launch {
            store.removeUserDomain(blocked, domain)
            reloadLists()
        }
    }

    if (askPinOff) {
        PinVerifyDialog(
            auth = auth,
            title = "Apagar protección web",
            onDismiss = { askPinOff = false },
            onVerified = { askPinOff = false; stopProtection() },
        )
    }

    DetailScaffold("Protección web", onBack) {
        Text(
            "Bloquea dominios de phishing y de distribución de malware antes de que se abran. Funciona con todas tus cuentas puestas.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text("Protección web", style = MaterialTheme.typography.titleSmall)
                        Text(
                            if (running) "Filtrando consultas DNS con una VPN local."
                            else "Apagada. Al activarla, Android pide tu permiso de VPN.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = running,
                        onCheckedChange = { want ->
                            if (want) enable() else if (authState.hasPin) askPinOff = true else stopProtection()
                        },
                    )
                }
                StatusBadge(if (running) ProtectionStatus.ACTIVADA else ProtectionStatus.DESACTIVADA)
                if (!authState.hasPin) {
                    OutlinedButton(onClick = onCreatePin, modifier = Modifier.fillMaxWidth()) {
                        Text("Crear PIN para que no puedan apagarla")
                    }
                }
            }
        }
        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        }

        if (clock.pause.active) {
            GuardianCard(containerColor = MaterialTheme.colorScheme.primaryContainer) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Internet en pausa", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    Text(
                        describePause(clock.pause) + " La pausa y los horarios se configuran en el Modo infantil.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                }
            }
        }

        SectionTitle("Después de reiniciar")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    lastRestore?.let { "Último intento (${formatter.format(Date(it.timeMillis))}): protección web ${it.message}" }
                        ?: "Todavía no hay un reinicio registrado con esta versión. Tras el próximo, aquí verás qué pasó.",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    if (alwaysOn) "«VPN siempre activada»: SÍ. Android la reinicia sola después de cada reinicio."
                    else "«VPN siempre activada»: no verificada (se comprueba cuando la protección se enciende).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "La forma más fiable de que vuelva sola es «VPN siempre activada»: Ajustes de VPN > APK Guardian > engranaje > «VPN siempre activada». No actives «Bloquear conexiones sin VPN».",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        try {
                            context.startActivity(Intent(Settings.ACTION_VPN_SETTINGS))
                        } catch (e: Exception) {
                            message = "Este teléfono no ofrece esa pantalla. Búscala en Ajustes > Conexiones > Más ajustes de conexión > VPN."
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("Abrir ajustes de VPN") }
            }
        }

        SectionTitle("Esta sesión")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dominios bloqueados: $blockedCount", style = MaterialTheme.typography.titleSmall)
                if (recent.isEmpty()) {
                    Text(
                        "Todavía no se bloqueó ninguno.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    BulletList(recent.take(8))
                }
            }
        }

        SectionTitle("Listas de dominios peligrosos")
        Text(
            "Son listas públicas de terceros. Se descargan solo cuando pulsas «Actualizar»; hasta entonces no hay nada que bloquear.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        ListSource.values().forEach { source ->
            val info by store.sourceInfo(source.id).collectAsState(initial = SourceInfo(null, null))
            GuardianCard {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(source.title, style = MaterialTheme.typography.titleSmall)
                            Text(
                                source.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Switch(
                            checked = source.id in enabledSources,
                            onCheckedChange = { on ->
                                scope.launch {
                                    store.setSourceEnabled(source.id, on)
                                    reloadLists()
                                }
                            },
                        )
                    }
                    Text(
                        info.updatedMillis?.let { "Actualizada: ${formatter.format(Date(it))} · ${info.count ?: 0} dominios" }
                            ?: "Sin descargar todavía",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    OutlinedButton(
                        onClick = { update(source) },
                        enabled = updating == null,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text(if (updating == source.id) "Descargando..." else "Actualizar") }
                }
            }
        }

        SectionTitle("Tus listas")
        DomainListEditor(
            title = "Lista negra",
            description = "Dominios que quieres bloquear siempre, con sus subdominios.",
            items = userBlocked,
            onAdd = { addDomain(true, it) },
            onRemove = { removeDomain(true, it) },
        )
        DomainListEditor(
            title = "Lista blanca",
            description = "Dominios que nunca se bloquean, aunque estén en una lista descargada.",
            items = userAllowed,
            onAdd = { addDomain(false, it) },
            onRemove = { removeDomain(false, it) },
        )
        DomainListEditor(
            title = "Permitidos durante la pausa de internet",
            description = "Con internet en pausa se bloquea todo salvo estos dominios (por ejemplo, el de una app de mensajes para llamar a tus padres).",
            items = pauseAllowed,
            onAdd = { addPauseDomain(it) },
            onRemove = { domain ->
                scope.launch {
                    store.removePauseAllowed(domain)
                    reloadLists()
                }
            },
        )

        SectionTitle("Cómo funciona y límites")
        BulletList(
            listOf(
                "Solo filtra por nombre de dominio. No lee ni descifra HTTPS ni instala certificados.",
                "Servicios esenciales (Google, WhatsApp, GitHub…) nunca se bloquean por una lista descargada.",
                "Android permite una sola VPN activa: si activas otra, esta se apaga, y al contrario.",
                "No bloquea todos los anuncios de todas las apps.",
                "Si «DNS privado» está en un proveedor fijo, o el navegador usa «DNS seguro», esas consultas saltan este filtro.",
                "El tráfico normal no pasa por la VPN, así que casi no gasta batería.",
            )
        )
    }
}

@Composable
private fun DomainListEditor(
    title: String,
    description: String,
    items: Set<String>,
    onAdd: (String) -> Boolean,
    onRemove: (String) -> Unit,
) {
    var text by remember { mutableStateOf("") }
    GuardianCard {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("$title (${items.size})", style = MaterialTheme.typography.titleSmall)
            Text(
                description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    label = { Text("Dominio") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                Button(onClick = { if (onAdd(text)) text = "" }, enabled = text.isNotBlank()) { Text("Añadir") }
            }
            items.sorted().take(50).forEach { domain ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(domain, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    IconButton(onClick = { onRemove(domain) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Quitar $domain")
                    }
                }
            }
        }
    }
}
