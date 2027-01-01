package com.apkguardian

import com.apkguardian.core.schedule.Days
import com.apkguardian.core.schedule.PauseLogic
import com.apkguardian.core.schedule.PhoneNumber
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.core.schedule.ScheduleCodec
import com.apkguardian.core.schedule.ScheduleLogic
import com.apkguardian.core.schedule.TimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ScheduleLogicTest {
    // 1 = lunes ... 7 = domingo
    private fun day(vararg d: Int) = d.fold(0) { acc, x -> acc or (1 shl (x - 1)) }

    private val normal = Schedule("a", "Estudio", day(1, 2, 3, 4, 5), 15 * 60, 17 * 60, false, true)
    private val night = Schedule("b", "Noche", Days.ALL, 22 * 60, 6 * 60, true, true)

    @Test fun horarioNormal() {
        assertTrue(ScheduleLogic.isActive(normal, 1, 15 * 60))
        assertTrue(ScheduleLogic.isActive(normal, 3, 16 * 60 + 59))
        assertFalse(ScheduleLogic.isActive(normal, 3, 17 * 60))
        assertFalse(ScheduleLogic.isActive(normal, 3, 14 * 60 + 59))
        assertFalse(ScheduleLogic.isActive(normal, 6, 16 * 60))
    }

    @Test fun horarioQueCruzaLaMedianoche() {
        assertTrue(ScheduleLogic.isActive(night, 2, 22 * 60))
        assertTrue(ScheduleLogic.isActive(night, 2, 23 * 60 + 59))
        assertTrue(ScheduleLogic.isActive(night, 3, 5 * 60 + 59))
        assertFalse(ScheduleLogic.isActive(night, 3, 6 * 60))
        assertFalse(ScheduleLogic.isActive(night, 3, 12 * 60))
    }

    @Test fun laMadrugadaPerteneceAlDiaEnQueEmpezo() {
        val soloViernes = night.copy(daysMask = day(5))
        assertTrue(ScheduleLogic.isActive(soloViernes, 5, 23 * 60))
        assertTrue(ScheduleLogic.isActive(soloViernes, 6, 3 * 60))
        assertFalse(ScheduleLogic.isActive(soloViernes, 5, 3 * 60))
        assertFalse(ScheduleLogic.isActive(soloViernes, 6, 23 * 60))
    }

    @Test fun domingoYLunesSeEnlazan() {
        val soloDomingo = night.copy(daysMask = day(7))
        assertTrue(ScheduleLogic.isActive(soloDomingo, 1, 2 * 60))
    }

    @Test fun apagadoOVacioNuncaEstaActivo() {
        assertFalse(ScheduleLogic.isActive(normal.copy(enabled = false), 1, 16 * 60))
        assertFalse(ScheduleLogic.isActive(normal.copy(startMinute = 600, endMinute = 600), 1, 600))
    }

    @Test fun pausaManualOPorHorario() {
        val now = 1_000_000L
        assertTrue(PauseLogic.isPaused(now, now + 1, emptyList(), 1, 12 * 60))
        assertFalse(PauseLogic.isPaused(now, now, emptyList(), 1, 12 * 60))
        assertTrue(PauseLogic.isPaused(now, 0, listOf(night), 2, 23 * 60))
        assertFalse(PauseLogic.isPaused(now, 0, listOf(normal), 2, 16 * 60))
        val state = PauseLogic.state(now, 0, listOf(night), 2, 23 * 60)
        assertEquals("Noche", state.scheduleName)
        assertEquals(6 * 60, state.scheduleEndMinute)
    }

    @Test fun lasHorasSeLeenYSeEscriben() {
        assertEquals(22 * 60 + 30, TimeOfDay.parse("22:30"))
        assertEquals(6 * 60, TimeOfDay.parse(" 6:00 "))
        assertNull(TimeOfDay.parse("24:00"))
        assertNull(TimeOfDay.parse("10:60"))
        assertNull(TimeOfDay.parse("abc"))
        assertEquals("06:05", TimeOfDay.format(6 * 60 + 5))
    }

    @Test fun descripcionDeDias() {
        assertEquals("Todos los días", Days.describe(Days.ALL))
        assertEquals("Lunes a viernes", Days.describe(Days.WEEKDAYS))
        assertEquals("Fines de semana", Days.describe(Days.WEEKEND))
        assertEquals("Lun, Mié", Days.describe(day(1, 3)))
    }

    @Test fun codecIdaYVuelta() {
        val list = listOf(normal, night.copy(name = "Con|barra"))
        val decoded = ScheduleCodec.decode(ScheduleCodec.encode(list))
        assertEquals(2, decoded.size)
        assertEquals(normal, decoded[0])
        assertEquals("Con barra", decoded[1].name)
    }

    @Test fun codecDescartaLoInvalido() {
        val raw = "a|ok|127|60|120|0|1\nmal|linea\nb|dias|0|60|120|0|1\nc|hora|127|2000|120|0|1\n|sinid|127|60|120|0|1"
        val decoded = ScheduleCodec.decode(raw)
        assertEquals(listOf("a"), decoded.map { it.id })
    }

    @Test fun telefonos() {
        assertEquals("+51987654321", PhoneNumber.clean("+51 987-654-321"))
        assertEquals("987654321", PhoneNumber.clean("(987) 654 321"))
        assertNull(PhoneNumber.clean("123"))
        assertNull(PhoneNumber.clean("abc"))
        assertNull(PhoneNumber.clean("98+7654321"))
        assertNull(PhoneNumber.clean("++51987654321"))
    }
}
