package com.apkguardian.core.web

enum class RestoreDecision { YA_ACTIVA, NO_PEDIDA, FALTA_PERMISO, INTENTAR }

/** Decide si hay que reactivar la protección web. Lógica pura. */
object RestorePlanner {
    fun decide(wantsOn: Boolean, running: Boolean, vpnPrepared: Boolean): RestoreDecision = when {
        running -> RestoreDecision.YA_ACTIVA
        !wantsOn -> RestoreDecision.NO_PEDIDA
        !vpnPrepared -> RestoreDecision.FALTA_PERMISO
        else -> RestoreDecision.INTENTAR
    }
}
