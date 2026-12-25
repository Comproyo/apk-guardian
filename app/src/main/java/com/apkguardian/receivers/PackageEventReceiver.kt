package com.apkguardian.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.apkguardian.core.realtime.PackageEventHandler

/**
 * Receptor declarado en el manifiesto. Android 8 o superior no le entrega «app instalada» con la app dormida,
 * pero sí otros avisos; el aviso en vivo lo da [com.apkguardian.core.realtime.RealtimeWatcher].
 */
class PackageEventReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        PackageEventHandler.handle(context, intent, goAsync())
    }
}
