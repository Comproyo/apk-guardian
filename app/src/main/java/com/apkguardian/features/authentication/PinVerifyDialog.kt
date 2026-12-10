package com.apkguardian.features.authentication

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.core.security.AuthState
import com.apkguardian.core.security.VerifyResult
import com.apkguardian.ui.components.PinEntry
import kotlinx.coroutines.launch

/** Pide el PIN antes de una acción sensible (por ejemplo, desactivar la protección). */
@Composable
fun PinVerifyDialog(
    auth: AuthRepository,
    title: String,
    onDismiss: () -> Unit,
    onVerified: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var message by remember { mutableStateOf<String?>(null) }
    var errorTick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier.fillMaxWidth(0.92f),
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PinEntry(
                    title = title,
                    subtitle = "Ingresa tu PIN de administrador.",
                    message = message,
                    errorTick = errorTick,
                    enabled = !busy,
                    keySize = 64.dp,
                    onComplete = { pin ->
                        busy = true
                        scope.launch {
                            val result = auth.verifyPin(pin)
                            busy = false
                            if (result is VerifyResult.Success) {
                                onVerified()
                            } else {
                                message = messageFor(result)
                                errorTick += 1
                            }
                        }
                    },
                )
                TextButton(onClick = onDismiss) { Text("Cancelar") }
            }
        }
    }
}

/**
 * Devuelve la acción para el interruptor "Pedir PIN al abrir".
 * Activar es inmediato; desactivar exige el PIN.
 */
@Composable
fun rememberRequirePinToggle(
    auth: AuthRepository,
    state: AuthState,
    onNeedCreatePin: () -> Unit,
): (Boolean) -> Unit {
    val scope = rememberCoroutineScope()
    var asking by remember { mutableStateOf(false) }

    if (asking) {
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar el PIN al abrir",
            onDismiss = { asking = false },
            onVerified = {
                asking = false
                scope.launch { auth.setRequireOnOpen(false) }
            },
        )
    }

    return { wantOn ->
        if (wantOn) {
            if (state.hasPin) scope.launch { auth.setRequireOnOpen(true) } else onNeedCreatePin()
        } else {
            asking = true
        }
    }
}
