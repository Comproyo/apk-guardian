package com.apkguardian.admin

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Avisos del sistema sobre el estado de administración. Cada cambio queda en el historial. */
class AdminReceiver : DeviceAdminReceiver() {

    override fun onEnabled(context: Context, intent: Intent) {
        record(context, SecurityEventType.ADMIN_ACTIVADO, "APK Guardian quedó como administrador.", Importance.INFO, true)
    }

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        record(
            context, SecurityEventType.ADMIN_DESACTIVACION_SOLICITADA,
            "Alguien abrió la pantalla para desactivar el administrador.", Importance.ALTA, null,
        )
        return "Si desactivas APK Guardian como administrador, se podrá desinstalar con facilidad y se perderá esta protección."
    }

    override fun onDisabled(context: Context, intent: Intent) {
        record(
            context, SecurityEventType.ADMIN_DESACTIVADO,
            "APK Guardian dejó de ser administrador.", Importance.ALTA, false,
        )
    }

    private fun record(context: Context, type: SecurityEventType, detail: String, importance: Importance, adminActive: Boolean?) {
        val pending = goAsync()
        val appContext = context.applicationContext
        CoroutineScope(Dispatchers.Default).launch {
            try {
                val log = SecurityEventLog(appContext)
                log.append(listOf(SecurityEvent(System.currentTimeMillis(), type, "", "", detail, importance, false)))
                if (adminActive != null) log.writeLastAdmin(adminActive)
            } finally {
                pending.finish()
            }
        }
    }
}
