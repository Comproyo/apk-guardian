package com.apkguardian.core.web

import android.content.Context
import android.content.Intent
import android.net.VpnService
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

data class RestoreResult(val decision: RestoreDecision, val started: Boolean, val message: String)

/** Reactiva la protección web si el usuario la dejó encendida, y comprueba si de verdad arrancó. */
object WebProtectionRestorer {
    private const val MAX_WAIT_MS = 6_000L

    suspend fun restore(context: Context): RestoreResult {
        val app = context.applicationContext
        val wants = WebProtectionStore(app).wantsOn.first()
        val running = WebProtectionState.running.value
        val prepared = try {
            VpnService.prepare(app) == null
        } catch (e: Exception) {
            false
        }

        val decision = RestorePlanner.decide(wants, running, prepared)
        when (decision) {
            RestoreDecision.YA_ACTIVA -> return RestoreResult(decision, true, "ya estaba activa.")
            RestoreDecision.NO_PEDIDA -> return RestoreResult(decision, false, "no estaba encendida.")
            RestoreDecision.FALTA_PERMISO -> return RestoreResult(
                decision, false, "no se reactivó: Android ya no tiene el permiso de VPN. Enciéndela de nuevo desde la app.",
            )
            RestoreDecision.INTENTAR -> Unit
        }

        try {
            app.startService(Intent(app, WebProtectionService::class.java))
        } catch (e: Exception) {
            return RestoreResult(
                decision, false,
                "no se reactivó: Android no permitió iniciarla en segundo plano (${e.javaClass.simpleName}). Se reintentará al abrir la app.",
            )
        }
        var waited = 0L
        while (waited < MAX_WAIT_MS && !WebProtectionState.running.value) {
            delay(250)
            waited += 250
        }
        return if (WebProtectionState.running.value) {
            RestoreResult(decision, true, "se reactivó sola.")
        } else {
            RestoreResult(decision, false, "se pidió iniciarla pero no llegó a encenderse.")
        }
    }
}
