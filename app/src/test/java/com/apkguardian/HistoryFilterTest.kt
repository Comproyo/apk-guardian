package com.apkguardian

import com.apkguardian.core.events.Importance
import com.apkguardian.features.history.HistoryCategory
import com.apkguardian.features.history.HistoryFilter
import com.apkguardian.features.history.HistoryItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryFilterTest {
    private val items = listOf(
        HistoryItem(3, "Aplicación nueva detectada", "Mi Juego · com.ejemplo.juego", "Origen: Archivo APK", Importance.ALTA, HistoryCategory.APLICACIONES),
        HistoryItem(2, "Intento de acceso fallido", "Acceso", "", Importance.ATENCION, HistoryCategory.ACCESO),
        HistoryItem(1, "Depuración USB activada", "USB y ADB", "Encendida", Importance.ALTA, HistoryCategory.USB),
    )

    @Test fun sinFiltrosDevuelveTodo() {
        assertEquals(3, HistoryFilter.apply(items, "", HistoryCategory.TODOS).size)
    }

    @Test fun filtraPorCategoria() {
        val result = HistoryFilter.apply(items, "", HistoryCategory.ACCESO)
        assertEquals(1, result.size)
        assertEquals("Acceso", result[0].subtitle)
    }

    @Test fun buscaIgnorandoMayusculas() {
        assertEquals(1, HistoryFilter.apply(items, "JUEGO", HistoryCategory.TODOS).size)
        assertEquals(1, HistoryFilter.apply(items, "archivo apk", HistoryCategory.TODOS).size)
    }

    @Test fun combinaBusquedaYCategoria() {
        assertTrue(HistoryFilter.apply(items, "juego", HistoryCategory.USB).isEmpty())
    }

    @Test fun csvEscapaComasYComillas() {
        val csv = HistoryFilter.toCsv(
            listOf(HistoryItem(1, "Evento, con coma", "App \"X\"", "", Importance.INFO, HistoryCategory.APLICACIONES))
        ) { "hoy" }
        val lines = csv.lines()
        assertEquals("fecha,categoria,evento,aplicacion,detalle,importancia", lines[0])
        assertEquals("hoy,Aplicaciones,\"Evento, con coma\",\"App \"\"X\"\"\",,Informativa", lines[1])
    }
}
