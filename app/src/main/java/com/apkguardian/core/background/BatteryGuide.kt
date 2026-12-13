package com.apkguardian.core.background

/** Pasos para que cada fabricante no suspenda la app. Los nombres de los menús varían según la versión. */
object BatteryGuide {

    fun titleFor(manufacturer: String): String = when (family(manufacturer)) {
        "samsung" -> "Samsung"
        "xiaomi" -> "Xiaomi, Redmi y POCO"
        "huawei" -> "Huawei y Honor"
        "oppo" -> "OPPO, Realme y OnePlus"
        "motorola" -> "Motorola"
        "sony" -> "Sony"
        else -> "Tu teléfono"
    }

    fun stepsFor(manufacturer: String): List<String> = when (family(manufacturer)) {
        "samsung" -> listOf(
            "Ajustes > Aplicaciones > APK Guardian > Batería > elige «Sin restricciones».",
            "Ajustes > Batería > Límites de uso en segundo plano > Apps que nunca se suspenden > agrega APK Guardian.",
            "En la misma pantalla, apaga «Suspender apps no usadas» o quita a APK Guardian de la lista de apps en suspensión.",
        )
        "xiaomi" -> listOf(
            "Ajustes > Aplicaciones > Administrar aplicaciones > APK Guardian > activa «Inicio automático».",
            "En esa misma pantalla, Ahorro de batería > «Sin restricciones».",
            "En Recientes, mantén pulsada la tarjeta de APK Guardian y toca el candado para fijarla.",
        )
        "huawei" -> listOf(
            "Ajustes > Batería > Inicio de aplicaciones > APK Guardian > apaga «Gestionar automáticamente».",
            "Activa los tres permisos: «Inicio automático», «Inicio secundario» y «Ejecutar en segundo plano».",
        )
        "oppo" -> listOf(
            "Ajustes > Aplicaciones > APK Guardian > Uso de batería > permite la actividad en segundo plano.",
            "Activa «Iniciar automáticamente» para APK Guardian.",
            "Ajustes > Batería > desactiva la optimización para APK Guardian.",
        )
        "motorola" -> listOf(
            "Ajustes > Aplicaciones > APK Guardian > Batería > elige «Sin restricciones».",
            "Ajustes > Batería > Optimización adaptable: quita a APK Guardian de las apps limitadas.",
        )
        "sony" -> listOf(
            "Ajustes > Batería > Ahorro de energía > Aplicaciones no optimizadas > agrega APK Guardian.",
        )
        else -> listOf(
            "Ajustes > Aplicaciones > APK Guardian > Batería > elige «Sin restricciones» (o «No optimizar»).",
            "Si tu teléfono tiene «Inicio automático» o «Ejecución en segundo plano», actívalo para APK Guardian.",
        )
    }

    private fun family(manufacturer: String): String {
        val name = manufacturer.lowercase()
        return when {
            "samsung" in name -> "samsung"
            "xiaomi" in name || "redmi" in name || "poco" in name -> "xiaomi"
            "huawei" in name || "honor" in name -> "huawei"
            "oppo" in name || "realme" in name || "oneplus" in name -> "oppo"
            "motorola" in name || "lenovo" in name -> "motorola"
            "sony" in name -> "sony"
            else -> "otro"
        }
    }
}
