package com.apkguardian.features.parental

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.apkguardian.core.schedule.PauseLogic
import com.apkguardian.core.schedule.PauseState
import com.apkguardian.core.schedule.Schedule
import com.apkguardian.core.schedule.ScheduleLogic
import com.apkguardian.core.schedule.TimeOfDay
import com.apkguardian.core.web.WebProtectionStore
import kotlinx.coroutines.delay
import java.text.DateFormat
import java.time.LocalDateTime
import java.util.Date

/** Qué está pasando ahora: si hay un horario de descanso activo y si internet está en pausa. */
data class ChildClockState(val rest: Schedule?, val pause: PauseState)

@Composable
fun rememberChildClock(): ChildClockState {
    val context = LocalContext.current
    val web = remember { WebProtectionStore(context) }
    val child = remember { ChildModeStore(context) }
    val pauseUntil by web.pauseUntil.collectAsState(initial = 0L)
    val schedules by child.schedules.collectAsState(initial = emptyList())
    var tick by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(15_000)
            tick = System.currentTimeMillis()
        }
    }
    val now = LocalDateTime.now()
    val minute = now.hour * 60 + now.minute
    return ChildClockState(
        rest = ScheduleLogic.activeNow(schedules, now.dayOfWeek.value, minute),
        pause = PauseLogic.state(tick, pauseUntil, schedules, now.dayOfWeek.value, minute),
    )
}

fun describePause(pause: PauseState): String = when {
    pause.manualUntilMillis != null ->
        "Hasta las ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(pause.manualUntilMillis))}."
    pause.scheduleEndMinute != null ->
        "Hasta las ${TimeOfDay.format(pause.scheduleEndMinute)}${pause.scheduleName?.let { " ($it)" } ?: ""}."
    else -> ""
}
