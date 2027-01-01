package com.apkguardian.core.schedule

/**
 * Un horario de descanso. Durante el horario, la pantalla infantil no muestra apps (solo el botón de llamada)
 * y, si [pauseInternet] está activado, la protección web bloquea los dominios (salvo los permitidos en la pausa).
 */
data class Schedule(
    val id: String,
    val name: String,
    /** Bit 0 = lunes ... bit 6 = domingo. */
    val daysMask: Int,
    val startMinute: Int,
    val endMinute: Int,
    val pauseInternet: Boolean,
    val enabled: Boolean,
)

object TimeOfDay {
    private val pattern = Regex("^\\s*(\\d{1,2}):(\\d{2})\\s*$")

    /** «22:30» -> minuto del día, o null si no es una hora válida. */
    fun parse(text: String): Int? {
        val match = pattern.matchEntire(text) ?: return null
        val hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].toInt()
        if (hour !in 0..23 || minute !in 0..59) return null
        return hour * 60 + minute
    }

    fun format(minuteOfDay: Int): String = "%02d:%02d".format(minuteOfDay / 60, minuteOfDay % 60)
}

object Days {
    const val ALL = 0b1111111
    const val WEEKDAYS = 0b0011111
    const val WEEKEND = 0b1100000

    /** Lunes a domingo. */
    val labels = listOf("L", "M", "X", "J", "V", "S", "D")
    private val names = listOf("Lun", "Mar", "Mié", "Jue", "Vie", "Sáb", "Dom")

    /** [dayOfWeek]: 1 = lunes ... 7 = domingo (como java.time.DayOfWeek). */
    fun has(mask: Int, dayOfWeek: Int): Boolean = ((mask shr (dayOfWeek - 1)) and 1) == 1

    fun describe(mask: Int): String = when (mask) {
        ALL -> "Todos los días"
        WEEKDAYS -> "Lunes a viernes"
        WEEKEND -> "Fines de semana"
        else -> names.filterIndexed { index, _ -> has(mask, index + 1) }.joinToString(", ")
    }
}

object ScheduleLogic {
    /** ¿Está activo el horario en ese día y minuto? Soporta horarios que cruzan la medianoche (22:00 a 06:00). */
    fun isActive(schedule: Schedule, dayOfWeek: Int, minuteOfDay: Int): Boolean {
        if (!schedule.enabled || schedule.startMinute == schedule.endMinute) return false
        return if (schedule.startMinute < schedule.endMinute) {
            Days.has(schedule.daysMask, dayOfWeek) &&
                minuteOfDay >= schedule.startMinute && minuteOfDay < schedule.endMinute
        } else {
            val previous = if (dayOfWeek == 1) 7 else dayOfWeek - 1
            (Days.has(schedule.daysMask, dayOfWeek) && minuteOfDay >= schedule.startMinute) ||
                (Days.has(schedule.daysMask, previous) && minuteOfDay < schedule.endMinute)
        }
    }

    fun activeNow(schedules: List<Schedule>, dayOfWeek: Int, minuteOfDay: Int): Schedule? =
        schedules.firstOrNull { isActive(it, dayOfWeek, minuteOfDay) }
}

data class PauseState(
    val active: Boolean,
    /** Si la pausa es manual: hasta cuándo. */
    val manualUntilMillis: Long?,
    /** Si la pausa viene de un horario: cuál y a qué hora termina. */
    val scheduleName: String?,
    val scheduleEndMinute: Int?,
)

/** Decide si internet está en pausa: por una pausa manual o por un horario con pausa de internet. */
object PauseLogic {
    fun state(
        nowMillis: Long,
        pauseUntilMillis: Long,
        schedules: List<Schedule>,
        dayOfWeek: Int,
        minuteOfDay: Int,
    ): PauseState {
        val manual = pauseUntilMillis > nowMillis
        val schedule = schedules.firstOrNull { it.pauseInternet && ScheduleLogic.isActive(it, dayOfWeek, minuteOfDay) }
        return PauseState(
            active = manual || schedule != null,
            manualUntilMillis = if (manual) pauseUntilMillis else null,
            scheduleName = schedule?.name,
            scheduleEndMinute = schedule?.endMinute,
        )
    }

    fun isPaused(
        nowMillis: Long,
        pauseUntilMillis: Long,
        schedules: List<Schedule>,
        dayOfWeek: Int,
        minuteOfDay: Int,
    ): Boolean = state(nowMillis, pauseUntilMillis, schedules, dayOfWeek, minuteOfDay).active
}

/** Guarda y lee los horarios como texto, descartando lo que no sea válido. */
object ScheduleCodec {
    const val MAX = 20

    private fun clean(text: String) = text.replace('|', ' ').replace('\n', ' ').replace('\r', ' ').trim()

    fun encode(schedules: List<Schedule>): String = schedules.take(MAX).joinToString("\n") {
        listOf(
            clean(it.id), clean(it.name), it.daysMask, it.startMinute, it.endMinute,
            if (it.pauseInternet) 1 else 0, if (it.enabled) 1 else 0,
        ).joinToString("|")
    }

    fun decode(raw: String): List<Schedule> = raw.lines().mapNotNull { line ->
        val p = line.split("|")
        if (p.size != 7 || p[0].isBlank()) return@mapNotNull null
        val days = p[2].toIntOrNull() ?: return@mapNotNull null
        val start = p[3].toIntOrNull() ?: return@mapNotNull null
        val end = p[4].toIntOrNull() ?: return@mapNotNull null
        if (days !in 1..Days.ALL || start !in 0..1439 || end !in 0..1439) return@mapNotNull null
        Schedule(p[0], p[1].ifBlank { "Horario" }, days, start, end, p[5] == "1", p[6] == "1")
    }.take(MAX)
}

object PhoneNumber {
    /** Deja solo dígitos y un «+» inicial. null si no parece un teléfono (5 a 15 dígitos). */
    fun clean(raw: String): String? {
        val kept = raw.trim().filter { it.isDigit() || it == '+' }
        if (kept.isEmpty()) return null
        if (kept.count { it == '+' } > 1 || (kept.contains('+') && !kept.startsWith("+"))) return null
        val digits = kept.count { it.isDigit() }
        return if (digits in 5..15) kept else null
    }
}
