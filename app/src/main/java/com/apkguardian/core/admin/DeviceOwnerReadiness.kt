package com.apkguardian.core.admin

import android.content.Context
import android.os.UserManager
import com.apkguardian.core.compatibility.SystemChecks

enum class Readiness { OK, PROBLEMA, VERIFICAR }

data class ReadinessItem(val title: String, val detail: String, val state: Readiness)

/**
 * Condiciones que Android exige para activar Device Owner en un teléfono ya configurado.
 * Solo se informa de lo que se puede leer de verdad; el resto se marca para revisar a mano.
 */
object DeviceOwnerReadiness {

    fun evaluate(context: Context): List<ReadinessItem> {
        val items = mutableListOf<ReadinessItem>()

        items += if (SystemChecks.isDevicePolicyAvailable(context)) {
            ReadinessItem("Administración de dispositivos", "Este teléfono la ofrece.", Readiness.OK)
        } else {
            ReadinessItem(
                "Administración de dispositivos",
                "Este teléfono no ofrece la función. Device Owner no es posible aquí.", Readiness.PROBLEMA,
            )
        }

        items += when (SystemChecks.isUsbDebuggingEnabled(context)) {
            true -> ReadinessItem("Depuración USB", "Activada. Es necesaria para el comando.", Readiness.OK)
            false -> ReadinessItem(
                "Depuración USB",
                "Desactivada. Actívala en Opciones de desarrollador solo mientras ejecutas el comando.", Readiness.VERIFICAR,
            )
            null -> ReadinessItem("Depuración USB", "No se pudo leer. Revisa Opciones de desarrollador.", Readiness.VERIFICAR)
        }

        val profiles = try {
            (context.getSystemService(Context.USER_SERVICE) as UserManager).userProfiles.size
        } catch (e: Exception) {
            -1
        }
        items += when {
            profiles > 1 -> ReadinessItem(
                "Perfiles adicionales",
                "Hay $profiles perfiles (por ejemplo perfil de trabajo, Carpeta segura o espacio paralelo). Elimínalos antes de continuar.",
                Readiness.PROBLEMA,
            )
            profiles == 1 -> ReadinessItem("Perfiles adicionales", "No se ve ningún perfil extra.", Readiness.OK)
            else -> ReadinessItem("Perfiles adicionales", "No se pudo leer.", Readiness.VERIFICAR)
        }

        items += ReadinessItem(
            "Cuentas en el teléfono",
            "Android exige que no haya cuentas (Google, Samsung, Xiaomi, etc.). La app no puede leerlas sin pedir un permiso extra; revísalo en Ajustes > Cuentas.",
            Readiness.VERIFICAR,
        )
        items += ReadinessItem(
            "Usuarios adicionales",
            "Invitado, segundo espacio o usuarios extra también lo impiden. Revísalo en Ajustes > Sistema > Varios usuarios.",
            Readiness.VERIFICAR,
        )
        return items
    }
}
