package com.apkguardian.core.compatibility

data class DiagnosticItem(val name: String, val status: ProtectionStatus, val detail: String)

/** Informe de diagnóstico en texto. No contiene PIN, nombres de cuentas ni datos personales. */
object DiagnosticsFormatter {
    fun report(
        appVersion: String,
        generatedAt: String,
        device: List<Pair<String, String>>,
        items: List<DiagnosticItem>,
    ): String = buildString {
        appendLine("Informe de diagnóstico de APK Guardian")
        appendLine("Versión de la app: $appVersion")
        appendLine("Generado: $generatedAt")
        appendLine()
        appendLine("DISPOSITIVO")
        device.forEach { (label, value) -> appendLine("- $label: $value") }
        appendLine()
        appendLine("FUNCIONES")
        items.forEach { item ->
            appendLine("- ${item.name}: ${item.status.label}")
            if (item.detail.isNotBlank()) appendLine("    ${item.detail}")
        }
    }.trimEnd()
}
