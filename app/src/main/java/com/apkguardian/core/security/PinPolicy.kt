package com.apkguardian.core.security

import java.security.SecureRandom

object PinPolicy {
    const val PIN_LENGTH = 6

    fun isValidFormat(pin: String): Boolean =
        pin.length == PIN_LENGTH && pin.all { it in '0'..'9' }

    /** Rechaza PIN triviales: repetidos, secuencias y patrones que se repiten. */
    fun isWeak(pin: String): Boolean {
        if (pin.all { it == pin[0] }) return true
        val diffs = pin.zipWithNext { a, b -> b - a }
        if (diffs.all { it == 1 } || diffs.all { it == -1 }) return true
        for (period in 1..3) {
            if (PIN_LENGTH % period == 0 && pin == pin.take(period).repeat(PIN_LENGTH / period)) return true
        }
        return false
    }
}

object EmergencyCode {
    // Sin caracteres ambiguos (0/O, 1/I/L). 31 símbolos x 16 posiciones = unos 79 bits.
    private const val ALPHABET = "ABCDEFGHJKMNPQRSTUVWXYZ23456789"
    private const val LENGTH = 16

    fun generate(): String {
        val random = SecureRandom()
        return buildString { repeat(LENGTH) { append(ALPHABET[random.nextInt(ALPHABET.length)]) } }
    }

    fun format(code: String): String = code.chunked(4).joinToString("-")

    fun normalize(input: String): String =
        input.uppercase().filter { it.isLetterOrDigit() }
}
