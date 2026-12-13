package com.apkguardian.features.history

import com.apkguardian.core.events.Importance

enum class HistoryCategory(val label: String) {
    TODOS("Todos"),
    APLICACIONES("Aplicaciones"),
    ACCESO("Acceso"),
    ADMINISTRACION("Administración"),
    USB("USB y ADB"),
    WEB("Web"),
    SISTEMA("Sistema"),
}

data class HistoryItem(
    val time: Long,
    val title: String,
    val subtitle: String,
    val detail: String,
    val importance: Importance,
    val category: HistoryCategory,
)

/** Lógica pura (sin Android) para poder probarla. */
object HistoryFilter {

    fun apply(items: List<HistoryItem>, query: String, category: HistoryCategory): List<HistoryItem> {
        val text = query.trim()
        return items.filter { item ->
            (category == HistoryCategory.TODOS || item.category == category) &&
                (text.isEmpty() ||
                    item.title.contains(text, ignoreCase = true) ||
                    item.subtitle.contains(text, ignoreCase = true) ||
                    item.detail.contains(text, ignoreCase = true))
        }
    }

    private fun csvField(value: String): String {
        val clean = value.replace("\r", " ").replace("\n", " ")
        return if (clean.contains(',') || clean.contains('"')) "\"" + clean.replace("\"", "\"\"") + "\"" else clean
    }

    /** Texto CSV listo para compartir. No incluye PIN ni datos de acceso sensibles. */
    fun toCsv(items: List<HistoryItem>, formatTime: (Long) -> String): String {
        val header = "fecha,categoria,evento,aplicacion,detalle,importancia"
        val rows = items.map { i ->
            listOf(
                formatTime(i.time), i.category.label, i.title, i.subtitle, i.detail, i.importance.label,
            ).joinToString(",") { csvField(it) }
        }
        return (listOf(header) + rows).joinToString("\n")
    }
}
