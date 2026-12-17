package com.apkguardian.core.background

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.apkguardian.MainActivity
import com.apkguardian.R
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventType

/** Avisos de seguridad. Solo se envían eventos de importancia alta y un único aviso a la vez. */
object Notifier {
    private const val CHANNEL = "security_alerts"
    private const val NOTIFICATION_ID = 1001

    /** true si Android permite mostrar avisos de esta app ahora mismo. */
    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) return false
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    private fun ensureChannel(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(CHANNEL, "Alertas de seguridad", NotificationManager.IMPORTANCE_HIGH).apply {
            description = "Aplicaciones de riesgo alto, depuración USB y cambios del administrador."
        }
        manager.createNotificationChannel(channel)
    }

    /**
     * Avisa de los eventos de importancia alta y, si [includeNewApps], de cada aplicación nueva.
     * Un único aviso a la vez. No hace nada si no hay nada que avisar o no hay permiso.
     */
    @SuppressLint("MissingPermission")
    fun notifyAlerts(context: Context, events: List<SecurityEvent>, includeNewApps: Boolean = false) {
        val alerts = events.filter {
            it.importance == Importance.ALTA || (includeNewApps && it.type == SecurityEventType.APP_NUEVA)
        }
        if (alerts.isEmpty() || !canNotify(context)) return
        val first = alerts[0]
        send(
            context,
            title = if (alerts.size == 1) first.type.label else "${alerts.size} avisos de seguridad",
            text = if (alerts.size == 1) {
                if (first.type == SecurityEventType.APP_NUEVA) "${first.appLabel}. Apruébala o restríngela en APK Guardian."
                else first.appLabel.ifBlank { first.detail }
            } else {
                alerts.joinToString(", ") { it.appLabel.ifBlank { it.type.label } }
            },
        )
    }

    @SuppressLint("MissingPermission")
    fun sendTest(context: Context): Boolean {
        if (!canNotify(context)) return false
        send(context, "Aviso de prueba", "Los avisos de APK Guardian funcionan.")
        return true
    }

    @SuppressLint("MissingPermission")
    private fun send(context: Context, title: String, text: String) {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context, 0, Intent(context, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(open)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notification)
    }
}
