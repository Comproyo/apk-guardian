package com.apkguardian.core.background

import com.apkguardian.core.compatibility.ProtectionStatus

data class BackgroundEvaluation(val status: ProtectionStatus, val detail: String)

/** Estado real de la revisión en segundo plano, según la última vez que se ejecutó de verdad. */
object BackgroundStatus {
    const val FRESH_MS = 3L * 60 * 60 * 1000

    fun evaluate(
        enabled: Boolean,
        lastRunMillis: Long?,
        nowMillis: Long,
        aggressiveManufacturer: Boolean,
        ignoringBatteryOptimizations: Boolean?,
    ): BackgroundEvaluation {
        if (!enabled) {
            return BackgroundEvaluation(ProtectionStatus.DESACTIVADA, "La revisión periódica está apagada.")
        }
        if (lastRunMillis == null) {
            return BackgroundEvaluation(
                ProtectionStatus.NO_VERIFICADA,
                "Programada cada hora, pero todavía no se ha ejecutado. Pulsa «Revisar ahora» para comprobarlo.",
            )
        }
        val age = nowMillis - lastRunMillis
        if (age <= FRESH_MS) {
            return BackgroundEvaluation(ProtectionStatus.ACTIVADA, "Última revisión hace ${ago(age)}.")
        }
        return if (aggressiveManufacturer && ignoringBatteryOptimizations != true) {
            BackgroundEvaluation(
                ProtectionStatus.LIMITADA_FABRICANTE,
                "No se ejecuta desde hace ${ago(age)}. Tu fabricante puede estar limitando la app: revisa la guía de batería.",
            )
        } else {
            BackgroundEvaluation(ProtectionStatus.NO_VERIFICADA, "No se ejecuta desde hace ${ago(age)}.")
        }
    }

    fun ago(millis: Long): String {
        val minutes = (millis / 60_000).coerceAtLeast(0)
        return when {
            minutes < 1 -> "menos de un minuto"
            minutes < 60 -> "$minutes min"
            minutes < 48 * 60 -> "${minutes / 60} h"
            else -> "${minutes / (24 * 60)} días"
        }
    }
}
