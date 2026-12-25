package com.apkguardian.core.realtime

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Escucha en vivo las instalaciones. Desde Android 8, un receptor declarado en el manifiesto ya no recibe
 * «app instalada»: hace falta un proceso vivo con un receptor registrado. Varios componentes pueden pedirlo
 * (la pantalla abierta, la VPN de la protección web y el servicio de vigilancia); se apaga cuando ninguno lo necesita.
 */
object RealtimeWatcher {
    private val owners = mutableSetOf<String>()
    private var receiver: BroadcastReceiver? = null
    private val _active = MutableStateFlow(false)

    /** true mientras haya un receptor registrado en un proceso vivo. */
    val active: StateFlow<Boolean> = _active

    @Synchronized
    fun start(context: Context, owner: String) {
        owners.add(owner)
        if (receiver == null) {
            val appContext = context.applicationContext
            val created = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    PackageEventHandler.handle(context, intent, goAsync())
                }
            }
            val filter = IntentFilter().apply {
                addAction(Intent.ACTION_PACKAGE_ADDED)
                addAction(Intent.ACTION_PACKAGE_REMOVED)
                addAction(Intent.ACTION_PACKAGE_REPLACED)
                addDataScheme("package")
            }
            try {
                ContextCompat.registerReceiver(appContext, created, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
                receiver = created
            } catch (e: Exception) {
                owners.remove(owner)
                return
            }
        }
        _active.value = receiver != null
    }

    @Synchronized
    fun stop(context: Context, owner: String) {
        owners.remove(owner)
        if (owners.isEmpty()) {
            receiver?.let {
                try {
                    context.applicationContext.unregisterReceiver(it)
                } catch (e: Exception) {
                    // Ya estaba desregistrado.
                }
            }
            receiver = null
            _active.value = false
        }
    }
}
