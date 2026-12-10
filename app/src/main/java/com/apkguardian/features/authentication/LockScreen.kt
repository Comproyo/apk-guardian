package com.apkguardian.features.authentication

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.EmergencyCode
import com.apkguardian.core.security.PinPolicy
import com.apkguardian.core.security.SessionLock
import com.apkguardian.core.security.VerifyResult
import com.apkguardian.ui.components.IconBadge
import com.apkguardian.ui.components.PinEntry
import com.apkguardian.ui.components.Reveal
import com.apkguardian.ui.components.SecureWindow
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun LockGate(auth: AuthRepository) {
    var recovering by remember { mutableStateOf(false) }
    if (recovering) {
        RecoveryScreen(
            auth = auth,
            onCancel = { recovering = false },
            onRecovered = { SessionLock.unlocked = true },
        )
    } else {
        LockScreen(auth = auth, onForgot = { recovering = true })
    }
}

@Composable
private fun LockScreen(auth: AuthRepository, onForgot: () -> Unit) {
    SecureWindow()
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var errorTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var lockEnd by remember { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    LaunchedEffect(lockEnd) {
        while (SystemClock.elapsedRealtime() < lockEnd) {
            now = SystemClock.elapsedRealtime()
            delay(500)
        }
        now = SystemClock.elapsedRealtime()
        if (lockEnd != 0L) message = null
    }
    val locked = lockEnd > now
    val shownMessage = if (locked) "Demasiados intentos. Espera ${formatDuration(lockEnd - now)}." else message

    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            Reveal(0) { IconBadge(Icons.Default.Lock, filled = true, size = 64) }
            PinEntry(
                title = "APK Guardian",
                subtitle = "Ingresa tu PIN para continuar",
                message = shownMessage,
                errorTick = errorTick,
                enabled = !busy && !locked,
                onComplete = { pin ->
                    busy = true
                    scope.launch {
                        val result = auth.verifyPin(pin)
                        busy = false
                        when (result) {
                            is VerifyResult.Success -> SessionLock.unlocked = true
                            is VerifyResult.Locked -> {
                                lockEnd = SystemClock.elapsedRealtime() + result.remainingMs
                                errorTick += 1
                            }
                            else -> {
                                message = messageFor(result)
                                errorTick += 1
                            }
                        }
                    }
                },
            )
            TextButton(onClick = onForgot) { Text("¿Olvidaste tu PIN?") }
        }
    }
}

@Composable
fun RecoveryScreen(auth: AuthRepository, onCancel: () -> Unit, onRecovered: () -> Unit) {
    SecureWindow()
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var code by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var errorTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (step) {
                0 -> {
                    Text("Recuperar acceso", style = MaterialTheme.typography.headlineSmall)
                    Text(
                        "Ingresa el código de emergencia que guardaste al configurarlo.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                    )
                    OutlinedTextField(
                        value = code,
                        onValueChange = { code = it.take(24) },
                        label = { Text("Código de emergencia") },
                        singleLine = true,
                        enabled = !busy,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Characters,
                            keyboardType = KeyboardType.Ascii,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text(
                        message ?: " ",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.height(54.dp),
                    )
                    Button(
                        enabled = !busy && EmergencyCode.normalize(code).length >= 12,
                        modifier = Modifier.fillMaxWidth().height(52.dp),
                        onClick = {
                            busy = true
                            scope.launch {
                                val result = auth.verifyEmergencyCode(code)
                                busy = false
                                if (result is VerifyResult.Success) {
                                    message = null
                                    step = 1
                                } else {
                                    message = emergencyMessage(result)
                                }
                            }
                        },
                    ) { Text("Verificar código") }
                }
                else -> {
                    PinEntry(
                        title = if (step == 1) "Crea un PIN nuevo" else "Confirma el PIN nuevo",
                        subtitle = if (step == 1) "Elige 6 dígitos. Evita fechas y secuencias." else null,
                        message = message,
                        errorTick = errorTick,
                        enabled = !busy,
                        resetKey = step,
                        onComplete = { pin ->
                            if (step == 1) {
                                if (PinPolicy.isWeak(pin)) {
                                    message = "Ese PIN es demasiado simple. Prueba con otro."
                                    errorTick += 1
                                } else {
                                    message = null
                                    firstPin = pin
                                    step = 2
                                }
                            } else if (pin != firstPin) {
                                message = "Los PIN no coinciden. Empieza de nuevo."
                                errorTick += 1
                                step = 1
                            } else {
                                busy = true
                                scope.launch {
                                    val ok = auth.recoverWithNewPin(pin)
                                    busy = false
                                    if (ok) onRecovered() else {
                                        message = "No se pudo guardar el PIN. Vuelve a empezar."
                                        errorTick += 1
                                        step = 0
                                    }
                                }
                            }
                        },
                    )
                }
            }
            TextButton(onClick = onCancel) { Text("Cancelar") }
        }
    }
}

private fun emergencyMessage(result: VerifyResult): String = when (result) {
    is VerifyResult.Wrong ->
        "Código incorrecto. Intentos restantes antes del bloqueo: ${result.attemptsLeft}."
    is VerifyResult.Locked ->
        "Demasiados intentos. Espera ${formatDuration(result.remainingMs)}."
    is VerifyResult.NotConfigured ->
        "No hay código de emergencia configurado. Si perdiste el PIN, solo puedes borrar los datos de la aplicación en Ajustes de Android."
    is VerifyResult.Failure ->
        "No se pudo verificar con el almacén seguro del dispositivo."
    is VerifyResult.Success -> ""
}
