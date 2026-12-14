package com.apkguardian.features.backup

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.apkguardian.core.backup.BackupCodec
import com.apkguardian.core.backup.BackupRepository
import com.apkguardian.core.backup.DecodedBackup
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.features.authentication.PinVerifyDialog
import com.apkguardian.ui.components.BulletList
import com.apkguardian.ui.components.DetailScaffold
import com.apkguardian.ui.components.GuardianCard
import com.apkguardian.ui.components.SectionTitle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.DateFormat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private enum class PendingAction { CREAR, RESTAURAR }

@Composable
fun BackupScreen(auth: AuthRepository, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val authState by auth.state.collectAsState(initial = AuthState())
    var message by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf<PendingAction?>(null) }
    var preview by remember { mutableStateOf<DecodedBackup.Ok?>(null) }
    var busy by remember { mutableStateOf(false) }
    val formatter = remember { DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT) }
    val versionName = remember {
        try {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "desconocida"
        } catch (e: Exception) {
            "desconocida"
        }
    }

    val createLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val ok = withContext(Dispatchers.IO) {
                    try {
                        val data = BackupRepository.collect(context)
                        val text = BackupCodec.encode(data, System.currentTimeMillis(), versionName)
                        context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray(Charsets.UTF_8)) } != null
                    } catch (e: Exception) {
                        false
                    }
                }
                message = if (ok) "Copia guardada." else "No se pudo guardar la copia."
                busy = false
            }
        }
    }

    val openLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            busy = true
            scope.launch {
                val decoded = withContext(Dispatchers.IO) {
                    try {
                        val bytes = context.contentResolver.openInputStream(uri)?.use { input ->
                            input.readNBytesCompat(BackupCodec.MAX_BYTES + 1)
                        }
                        if (bytes == null) DecodedBackup.Error("No se pudo abrir el archivo.")
                        else BackupCodec.decode(String(bytes, Charsets.UTF_8))
                    } catch (e: Exception) {
                        DecodedBackup.Error("No se pudo leer el archivo.")
                    }
                }
                when (decoded) {
                    is DecodedBackup.Ok -> preview = decoded
                    is DecodedBackup.Error -> message = decoded.message
                }
                busy = false
            }
        }
    }

    fun launch(action: PendingAction) {
        when (action) {
            PendingAction.CREAR -> createLauncher.launch(
                "apk-guardian-" + SimpleDateFormat("yyyyMMdd-HHmm", Locale.US).format(Date()) + ".json"
            )
            PendingAction.RESTAURAR -> openLauncher.launch(arrayOf("*/*"))
        }
    }

    fun request(action: PendingAction) {
        if (authState.hasPin) pin = action else launch(action)
    }

    pin?.let { action ->
        PinVerifyDialog(
            auth = auth,
            title = if (action == PendingAction.CREAR) "Crear copia" else "Restaurar copia",
            onDismiss = { pin = null },
            onVerified = { pin = null; launch(action) },
        )
    }

    preview?.let { ok ->
        AlertDialog(
            onDismissRequest = { preview = null },
            title = { Text("Restaurar esta copia") },
            text = {
                Text(
                    "Creada el ${if (ok.createdAt > 0) formatter.format(Date(ok.createdAt)) else "?"} con la versión ${ok.appVersion.ifBlank { "?" }}.\n\n" +
                        "• Apps permitidas del modo infantil: ${ok.data.childAllowed.size}\n" +
                        "• Lista negra web: ${ok.data.webBlocked.size} dominios\n" +
                        "• Lista blanca web: ${ok.data.webAllowed.size} dominios\n" +
                        "• Listas descargables activas: ${ok.data.webSources.size}\n\n" +
                        "Se reemplazarán tus ajustes actuales. Tu PIN no cambia."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val data = ok.data
                    preview = null
                    busy = true
                    scope.launch {
                        try {
                            BackupRepository.apply(context, data)
                            message = "Copia restaurada."
                        } catch (e: Exception) {
                            message = "No se pudo restaurar la copia."
                        }
                        busy = false
                    }
                }) { Text("Restaurar") }
            },
            dismissButton = { TextButton(onClick = { preview = null }) { Text("Cancelar") } },
        )
    }

    DetailScaffold("Copias de seguridad", onBack) {
        Text(
            "Guarda tus ajustes en un archivo para restaurarlos más tarde o en otro teléfono.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Button(
            onClick = { request(PendingAction.CREAR) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth().height(52.dp),
        ) { Text("Crear copia de seguridad") }
        OutlinedButton(
            onClick = { request(PendingAction.RESTAURAR) },
            enabled = !busy,
            modifier = Modifier.fillMaxWidth(),
        ) { Text("Restaurar una copia") }
        if (message != null) {
            Text(message.orEmpty(), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }

        SectionTitle("Qué incluye")
        BulletList(
            listOf(
                "Tema, revisión periódica y avisos.",
                "Apps permitidas del modo infantil.",
                "Listas negra y blanca de la protección web y las listas descargables activas.",
            )
        )
        SectionTitle("Qué no incluye")
        BulletList(
            listOf(
                "El PIN, el código de emergencia y las claves. Tras restaurar en otro teléfono, creas un PIN nuevo.",
                "Los bloqueos de Device Owner, que dependen del propio teléfono.",
                "El historial: se exporta aparte desde la pestaña Historial.",
            )
        )
        SectionTitle("Seguridad de la copia")
        GuardianCard {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    "Crear y restaurar piden tu PIN. El archivo lleva una huella de integridad: si alguien lo modifica, la restauración se rechaza. " +
                        "No está cifrado, así que guárdalo en un lugar privado: muestra qué apps permites y qué dominios bloqueas.",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
    }
}

/** Lee como máximo [limit] bytes sin cargar archivos enormes en memoria. */
private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
    val out = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8 * 1024)
    var total = 0
    while (total < limit) {
        val read = read(buffer, 0, minOf(buffer.size, limit - total))
        if (read < 0) break
        out.write(buffer, 0, read)
        total += read
    }
    return out.toByteArray()
}
