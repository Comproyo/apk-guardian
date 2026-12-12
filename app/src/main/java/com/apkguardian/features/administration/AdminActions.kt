package com.apkguardian.features.administration

import android.os.UserManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.events.Importance
import com.apkguardian.core.events.SecurityEvent
import com.apkguardian.core.events.SecurityEventLog
import com.apkguardian.core.events.SecurityEventType
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.features.authentication.PinVerifyDialog
import kotlinx.coroutines.launch

/** Perfiles de protección de un toque (requieren Device Owner). */
enum class Preset(val label: String) {
    APAGADA("Apagada"),
    RECOMENDADA("Recomendada"),
    MAXIMA("Máxima"),
    PERSONALIZADA("Personalizada"),
}

object AdminPresets {
    /** Bloquea instalar APK desde archivos, sin romper Google Play ni las actualizaciones de la tienda. */
    val recommendedKeys = listOf(
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY,
    )

    /** Se suman a las recomendadas en el perfil máximo. */
    val maximumExtraKeys = listOf(
        UserManager.DISALLOW_INSTALL_APPS,
        UserManager.DISALLOW_UNINSTALL_APPS,
        UserManager.DISALLOW_APPS_CONTROL,
        UserManager.DISALLOW_DEBUGGING_FEATURES,
    )

    val installKeys = listOf(
        UserManager.DISALLOW_INSTALL_APPS,
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES,
        UserManager.DISALLOW_INSTALL_UNKNOWN_SOURCES_GLOBALLY,
    )

    /** Perfil que describe el estado real del sistema. */
    fun current(dp: DevicePolicyController): Preset {
        val recommended = recommendedKeys.all { dp.hasRestriction(it) } && dp.isUninstallProtected()
        val extras = maximumExtraKeys.count { dp.hasRestriction(it) }
        val anything = recommendedKeys.any { dp.hasRestriction(it) } || extras > 0 || dp.isUninstallProtected()
        return when {
            !anything -> Preset.APAGADA
            recommended && extras == maximumExtraKeys.size -> Preset.MAXIMA
            recommended && extras == 0 -> Preset.RECOMENDADA
            else -> Preset.PERSONALIZADA
        }
    }

    /** true solo si Android confirmó cada cambio. */
    fun apply(dp: DevicePolicyController, preset: Preset): Boolean {
        val recommended = preset == Preset.RECOMENDADA || preset == Preset.MAXIMA
        val maximum = preset == Preset.MAXIMA
        var ok = true
        recommendedKeys.forEach { ok = dp.setRestriction(it, recommended) && ok }
        maximumExtraKeys.forEach { ok = dp.setRestriction(it, maximum) && ok }
        ok = dp.setUninstallProtected(recommended) && ok
        return ok
    }
}

/** Acciones que usan tanto el Panel como la pantalla de administración. */
class AdminToggles(
    val installBlock: (Boolean) -> Unit,
    val uninstall: (Boolean) -> Unit,
    val preset: (Preset) -> Unit,
)

/**
 * Reúne la lógica de activar y desactivar: confirmaciones al encender, PIN al apagar,
 * registro en el historial y mensajes claros cuando Android no lo permite.
 */
@Composable
fun rememberAdminToggles(
    auth: AuthRepository,
    dp: DevicePolicyController,
    hasPin: Boolean,
    onNeedPin: () -> Unit,
    onChanged: () -> Unit,
    onMessage: (String) -> Unit,
): AdminToggles {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val log = remember { SecurityEventLog(context) }
    var pendingPreset by remember { mutableStateOf<Preset?>(null) }
    var pinTitle by remember { mutableStateOf("") }
    var afterPin by remember { mutableStateOf<(() -> Unit)?>(null) }

    val adminLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onChanged()
    }

    fun record(detail: String) {
        scope.launch {
            log.append(
                listOf(
                    SecurityEvent(
                        System.currentTimeMillis(), SecurityEventType.RESTRICCION_CAMBIADA, "", "",
                        detail, Importance.ATENCION, false,
                    )
                )
            )
        }
    }

    fun askPin(title: String, action: () -> Unit) {
        if (!hasPin) {
            action()
        } else {
            pinTitle = title
            afterPin = action
        }
    }

    fun runPreset(preset: Preset) {
        val ok = AdminPresets.apply(dp, preset)
        onMessage(
            if (ok) "Protección ${preset.label.lowercase()} aplicada."
            else "Android rechazó parte del cambio. El estado que ves es el real."
        )
        if (ok) record("Perfil de protección: ${preset.label}.")
        onChanged()
    }

    pendingPreset?.let { preset ->
        AlertDialog(
            onDismissRequest = { pendingPreset = null },
            title = { Text("Protección ${preset.label.lowercase()}") },
            text = {
                Text(
                    if (preset == Preset.MAXIMA) {
                        "Se bloquearán TODAS las instalaciones (incluida Google Play), las desinstalaciones, forzar detención y la depuración USB. " +
                            "Para actualizar APK Guardian tendrás que apagar la protección con tu PIN."
                    } else {
                        "Se bloqueará instalar APK desde navegadores, WhatsApp, Telegram y gestores de archivos, y APK Guardian quedará " +
                            "protegida contra desinstalación. Google Play sigue funcionando. Para actualizar APK Guardian por archivo " +
                            "tendrás que apagar la protección con tu PIN."
                    }
                )
            },
            confirmButton = { TextButton(onClick = { pendingPreset = null; runPreset(preset) }) { Text("Activar") } },
            dismissButton = { TextButton(onClick = { pendingPreset = null }) { Text("Cancelar") } },
        )
    }

    afterPin?.let { action ->
        PinVerifyDialog(
            auth = auth,
            title = pinTitle,
            onDismiss = { afterPin = null },
            onVerified = { afterPin = null; action() },
        )
    }

    val installBlock: (Boolean) -> Unit = { want ->
        when {
            !dp.isDeviceOwner() -> onMessage("Bloquear instalaciones requiere Device Owner. Abre Administración avanzada.")
            want && !hasPin -> onNeedPin()
            want -> pendingPreset = Preset.RECOMENDADA
            else -> askPin("Desactivar bloqueo de instalaciones") {
                var ok = true
                AdminPresets.installKeys.forEach { ok = dp.setRestriction(it, false) && ok }
                onMessage(if (ok) "Bloqueo de instalaciones desactivado." else "Android rechazó parte del cambio.")
                if (ok) record("Bloqueo de instalaciones: desactivado.")
                onChanged()
            }
        }
    }

    val uninstall: (Boolean) -> Unit = { want ->
        when {
            want && !hasPin -> onNeedPin()
            dp.isDeviceOwner() && want -> {
                val ok = dp.setUninstallProtected(true)
                onMessage(if (ok) "APK Guardian quedó protegida contra desinstalación." else "Android no permitió el cambio.")
                if (ok) record("Protección contra desinstalación: activada.")
                onChanged()
            }
            dp.isDeviceOwner() -> askPin("Quitar protección contra desinstalación") {
                val ok = dp.setUninstallProtected(false)
                onMessage(if (ok) "Protección contra desinstalación desactivada." else "Android no permitió el cambio.")
                if (ok) record("Protección contra desinstalación: desactivada.")
                onChanged()
            }
            want -> try {
                adminLauncher.launch(dp.addAdminIntent())
            } catch (e: Exception) {
                onMessage("Este teléfono no permitió abrir la pantalla de administradores.")
            }
            else -> askPin("Desactivar administrador") {
                onMessage(if (dp.removeAdmin()) "Administrador desactivado." else "No se pudo desactivar.")
                onChanged()
            }
        }
    }

    val preset: (Preset) -> Unit = { target ->
        when {
            !dp.isDeviceOwner() -> onMessage("Los perfiles requieren Device Owner.")
            target == Preset.PERSONALIZADA -> Unit
            target == Preset.APAGADA -> askPin("Apagar la protección") { runPreset(Preset.APAGADA) }
            !hasPin -> onNeedPin()
            else -> pendingPreset = target
        }
    }

    return AdminToggles(installBlock, uninstall, preset)
}
