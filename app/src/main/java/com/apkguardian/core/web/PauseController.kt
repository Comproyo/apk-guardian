package com.apkguardian.core.web

import android.content.Context
import android.content.Intent

/** Pausa manual de internet. Funciona mientras la protección web (VPN local) esté encendida. */
object PauseController {
    suspend fun pauseFor(context: Context, minutes: Int) {
        WebProtectionStore(context).setPauseUntil(System.currentTimeMillis() + minutes * 60_000L)
        reload(context)
    }

    suspend fun resume(context: Context) {
        WebProtectionStore(context).setPauseUntil(0L)
        reload(context)
    }

    /** Pide al servicio que vuelva a leer la pausa y los horarios. */
    fun reload(context: Context) {
        if (!WebProtectionState.running.value) return
        try {
            context.applicationContext.startService(
                Intent(context.applicationContext, WebProtectionService::class.java).setAction(WebProtectionService.ACTION_RELOAD)
            )
        } catch (e: Exception) {
            // Se aplicará la próxima vez que se encienda la protección.
        }
    }
}
