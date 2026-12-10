package com.apkguardian.features.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.PinPolicy
import com.apkguardian.core.security.SessionLock
import com.apkguardian.core.security.VerifyResult
import com.apkguardian.ui.components.PinEntry
import com.apkguardian.ui.components.SecureWindow
import kotlinx.coroutines.launch

@Composable
private fun PinScreenFrame(closeLabel: String, onClose: () -> Unit, content: @Composable () -> Unit) {
    SecureWindow()
    Box(Modifier.fillMaxSize().systemBarsPadding(), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.verticalScroll(rememberScrollState()).padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            content()
            TextButton(onClick = onClose) { Text(closeLabel) }
        }
    }
}

/** Creación del PIN: se escribe dos veces y se rechazan PIN triviales. */
@Composable
fun PinCreateScreen(auth: AuthRepository, onDone: () -> Unit, onSkip: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var firstPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var errorTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    PinScreenFrame(closeLabel = "Ahora no", onClose = onSkip) {
        PinEntry(
            title = if (step == 0) "Crea tu PIN" else "Confirma tu PIN",
            subtitle = if (step == 0) "6 dígitos. Evita fechas y secuencias. Protege la configuración de APK Guardian." else "Escríbelo de nuevo.",
            message = message,
            errorTick = errorTick,
            enabled = !busy,
            resetKey = step,
            onComplete = { pin ->
                if (step == 0) {
                    if (PinPolicy.isWeak(pin)) {
                        message = "Ese PIN es demasiado simple. Prueba con otro."
                        errorTick += 1
                    } else {
                        message = null
                        firstPin = pin
                        step = 1
                    }
                } else if (pin != firstPin) {
                    message = "Los PIN no coinciden. Empieza de nuevo."
                    errorTick += 1
                    step = 0
                } else {
                    busy = true
                    scope.launch {
                        val ok = auth.createPin(pin)
                        busy = false
                        if (ok) {
                            SessionLock.unlocked = true
                            onDone()
                        } else {
                            message = "No se pudo guardar el PIN en el almacén seguro."
                            errorTick += 1
                            step = 0
                        }
                    }
                }
            },
        )
    }
}

/** Cambio de PIN: PIN actual, PIN nuevo y confirmación. */
@Composable
fun PinChangeScreen(auth: AuthRepository, onCancel: () -> Unit, onDone: () -> Unit) {
    val scope = rememberCoroutineScope()
    var step by remember { mutableIntStateOf(0) }
    var current by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var message by remember { mutableStateOf<String?>(null) }
    var errorTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    PinScreenFrame(closeLabel = "Cancelar", onClose = onCancel) {
        PinEntry(
            title = when (step) {
                0 -> "PIN actual"
                1 -> "PIN nuevo"
                else -> "Confirma el PIN nuevo"
            },
            subtitle = if (step == 1) "6 dígitos. Evita fechas y secuencias." else null,
            message = message,
            errorTick = errorTick,
            enabled = !busy,
            resetKey = step,
            onComplete = { pin ->
                when (step) {
                    0 -> {
                        busy = true
                        scope.launch {
                            val result = auth.verifyPin(pin, logSuccess = false)
                            busy = false
                            if (result is VerifyResult.Success) {
                                current = pin
                                message = null
                                step = 1
                            } else {
                                message = messageFor(result)
                                errorTick += 1
                            }
                        }
                    }
                    1 -> {
                        if (PinPolicy.isWeak(pin)) {
                            message = "Ese PIN es demasiado simple. Prueba con otro."
                            errorTick += 1
                        } else {
                            message = null
                            newPin = pin
                            step = 2
                        }
                    }
                    else -> {
                        if (pin != newPin) {
                            message = "Los PIN no coinciden. Empieza de nuevo."
                            errorTick += 1
                            step = 1
                        } else {
                            busy = true
                            scope.launch {
                                val result = auth.changePin(current, pin)
                                busy = false
                                if (result is VerifyResult.Success) {
                                    onDone()
                                } else {
                                    message = messageFor(result) ?: "No se pudo cambiar el PIN."
                                    errorTick += 1
                                    step = 0
                                }
                            }
                        }
                    }
                }
            },
        )
    }
}
