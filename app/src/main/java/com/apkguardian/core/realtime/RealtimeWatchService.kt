package com.apkguardian.core.realtime

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.apkguardian.MainActivity
import com.apkguardian.R

/**
 * Servicio opcional (apagado por defecto) que mantiene vivo el receptor de instalaciones para avisar al instante.
 * Android exige que un servicio así muestre una notificación fija; es silenciosa y de la prioridad más baja.
 * Mientras está activo no hace nada más que escuchar.
 */
class RealtimeWatchService : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startAsForeground()
        RealtimeWatcher.start(applicationContext, OWNER)
        return START_STICKY
    }

    override fun onDestroy() {
        RealtimeWatcher.stop(applicationContext, OWNER)
        super.onDestroy()
    }

    private fun startAsForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager?.createNotificationChannel(
            NotificationChannel(CHANNEL, "Vigilancia en tiempo real", NotificationManager.IMPORTANCE_MIN).apply {
                description = "Notificación fija y silenciosa mientras se vigilan las instalaciones."
            }
        )
        val open = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("Vigilando instalaciones")
            .setContentText("APK Guardian te avisa al instante de cada app nueva.")
            .setContentIntent(open)
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .build()
        ServiceCompat.startForeground(
            this, NOTIFICATION_ID, notification,
            if (Build.VERSION.SDK_INT >= 34) ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            else ServiceInfo.FOREGROUND_SERVICE_TYPE_MANIFEST,
        )
    }

    private companion object {
        const val OWNER = "service"
        const val CHANNEL = "realtime_watch"
        const val NOTIFICATION_ID = 1002
    }
}

object RealtimeController {
    /** Devuelve false si Android no permitió iniciarlo ahora. */
    fun start(context: Context): Boolean = try {
        ContextCompat.startForegroundService(context.applicationContext, Intent(context.applicationContext, RealtimeWatchService::class.java))
        true
    } catch (e: Exception) {
        false
    }

    fun stop(context: Context) {
        try {
            context.applicationContext.stopService(Intent(context.applicationContext, RealtimeWatchService::class.java))
        } catch (e: Exception) { }
    }
}
