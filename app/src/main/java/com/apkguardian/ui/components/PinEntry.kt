package com.apkguardian.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.apkguardian.core.security.PinPolicy
import kotlin.math.roundToInt
import kotlinx.coroutines.delay

/**
 * Entrada de PIN con teclado propio de 6 dígitos (no usa el teclado del sistema).
 * Cuando [errorTick] aumenta, los puntos vibran y se borran.
 * Cuando [resetKey] cambia, se vacía la entrada.
 */
@Composable
fun PinEntry(
    title: String,
    subtitle: String? = null,
    message: String? = null,
    errorTick: Int = 0,
    enabled: Boolean = true,
    resetKey: Any = Unit,
    keySize: Dp = 72.dp,
    onComplete: (String) -> Unit,
) {
    var digits by remember(resetKey) { mutableStateOf("") }
    val shake = remember { Animatable(0f) }

    LaunchedEffect(errorTick) {
        if (errorTick > 0) {
            for (target in listOf(-18f, 18f, -12f, 12f, -6f, 6f, 0f)) {
                shake.animateTo(target, tween(50))
            }
            delay(60)
            digits = ""
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        Box(Modifier.offset { IntOffset(shake.value.roundToInt(), 0) }) {
            PinDots(filled = digits.length, hasError = errorTick > 0 && shake.value != 0f)
        }
        // Reserva siempre el espacio del mensaje para que el teclado no salte.
        Text(
            message ?: " ",
            style = MaterialTheme.typography.bodySmall,
            color = if (message != null) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.height(36.dp),
        )
        PinPad(
            keySize = keySize,
            enabled = enabled,
            onDigit = { d ->
                if (enabled && digits.length < PinPolicy.PIN_LENGTH) {
                    digits += d
                    if (digits.length == PinPolicy.PIN_LENGTH) onComplete(digits)
                }
            },
            onBackspace = { if (enabled) digits = digits.dropLast(1) },
        )
    }
}

@Composable
private fun PinDots(filled: Int, hasError: Boolean) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        repeat(PinPolicy.PIN_LENGTH) { index ->
            val on = index < filled
            val size by animateDpAsState(
                targetValue = if (on) 16.dp else 12.dp,
                animationSpec = spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium),
                label = "dotSize",
            )
            val color by animateColorAsState(
                targetValue = when {
                    hasError -> MaterialTheme.colorScheme.error
                    on -> MaterialTheme.colorScheme.primary
                    else -> MaterialTheme.colorScheme.outlineVariant
                },
                animationSpec = tween(150),
                label = "dotColor",
            )
            Box(Modifier.size(18.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(size).clip(CircleShape).background(color))
            }
        }
    }
}

@Composable
private fun PinPad(keySize: Dp, enabled: Boolean, onDigit: (Char) -> Unit, onBackspace: () -> Unit) {
    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        listOf("123", "456", "789").forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                row.forEach { d ->
                    PadKey(keySize, enabled, onClick = { onDigit(d) }) {
                        Text(d.toString(), style = MaterialTheme.typography.titleLarge)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Spacer(Modifier.size(keySize))
            PadKey(keySize, enabled, onClick = { onDigit('0') }) {
                Text("0", style = MaterialTheme.typography.titleLarge)
            }
            PadKey(keySize, enabled, onClick = onBackspace) {
                Icon(Icons.Default.Clear, contentDescription = "Borrar", modifier = Modifier.size(24.dp))
            }
        }
    }
}

@Composable
private fun PadKey(keySize: Dp, enabled: Boolean, onClick: () -> Unit, content: @Composable () -> Unit) {
    val haptic = LocalHapticFeedback.current
    Box(
        modifier = Modifier
            .size(keySize)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}
