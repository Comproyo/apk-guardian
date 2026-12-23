package com.apkguardian.features.administration

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.apkguardian.core.admin.DevicePolicyController
import com.apkguardian.core.security.AuthRepository
import com.apkguardian.features.authentication.PinVerifyDialog

/** Acción del interruptor «Protección contra desinstalación» (administrador de dispositivo). */
class AdminToggles(val uninstall: (Boolean) -> Unit)

/**
 * Activar abre la pantalla oficial de Android; desactivar pide el PIN. Si no hay PIN, se propone crearlo
 * antes de activar, porque sin PIN cualquiera podría desactivarlo.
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
    var afterPin by remember { mutableStateOf<(() -> Unit)?>(null) }

    val adminLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) {
        onChanged()
    }

    afterPin?.let { action ->
        PinVerifyDialog(
            auth = auth,
            title = "Desactivar administrador",
            onDismiss = { afterPin = null },
            onVerified = { afterPin = null; action() },
        )
    }

    val uninstall: (Boolean) -> Unit = { want ->
        when {
            want && !hasPin -> onNeedPin()
            want -> try {
                adminLauncher.launch(dp.addAdminIntent())
            } catch (e: Exception) {
                onMessage("Este teléfono no permitió abrir la pantalla de administradores.")
            }
            else -> {
                val action = {
                    onMessage(if (dp.removeAdmin()) "Administrador desactivado." else "No se pudo desactivar.")
                    onChanged()
                }
                if (hasPin) afterPin = action else action()
            }
        }
    }
    return AdminToggles(uninstall)
}
