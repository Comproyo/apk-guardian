package com.apkguardian.core.compatibility

enum class StatusGroup { ACTIVA, LIMITADA, INACTIVA }

/** Estados oficiales del proyecto. Una protección solo es ACTIVADA si se ha verificado. */
enum class ProtectionStatus(val label: String, val group: StatusGroup) {
    ACTIVADA("ACTIVADA", StatusGroup.ACTIVA),
    DESACTIVADA("DESACTIVADA", StatusGroup.INACTIVA),
    NO_DISPONIBLE("NO DISPONIBLE", StatusGroup.INACTIVA),
    REQUIERE_AUTORIZACION("REQUIERE AUTORIZACIÓN", StatusGroup.LIMITADA),
    REQUIERE_DEVICE_OWNER("REQUIERE DEVICE OWNER", StatusGroup.LIMITADA),
    LIMITADA_FABRICANTE("LIMITADA POR EL FABRICANTE", StatusGroup.LIMITADA),
    NO_VERIFICADA("NO VERIFICADA", StatusGroup.INACTIVA),
}
