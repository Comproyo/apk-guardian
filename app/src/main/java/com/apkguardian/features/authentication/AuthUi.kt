package com.apkguardian.features.authentication

import com.apkguardian.core.security.VerifyResult

fun formatDuration(ms: Long): String {
    val totalSeconds = (ms + 999) / 1000
    val h = totalSeconds / 3600
    val m = (totalSeconds % 3600) / 60
    val s = totalSeconds % 60
    return when {
        h > 0 -> "${h} h ${m} min"
        m > 0 -> "${m} min ${s} s"
        else -> "${s} s"
    }
}

/** Texto para mostrar bajo el teclado según el resultado de una verificación. */
fun messageFor(result: VerifyResult): String? = when (result) {
    is VerifyResult.Success -> null
    is VerifyResult.Wrong ->
        if (result.attemptsLeft == 1) "PIN incorrecto. Queda 1 intento antes del bloqueo."
        else "PIN incorrecto. Quedan ${result.attemptsLeft} intentos antes del bloqueo."
    is VerifyResult.Locked -> "Demasiados intentos. Espera ${formatDuration(result.remainingMs)}."
    is VerifyResult.NotConfigured -> "No hay PIN configurado."
    is VerifyResult.Failure -> "No se pudo verificar con el almacén seguro del dispositivo."
}
