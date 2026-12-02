package io.github.hazymorning.zuhause.home

import android.text.format.DateFormat
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.haclient.CalendarEvent
import java.time.Instant
import java.time.ZoneId

/**
 * The briefing as one sentence in phrases: "Dinner with Sam at 18:30 · ", "The front door is open · ", "3 lights are
 * on."; each phrase carries the separator or the full stop after it, so a line can break between phrases only. Null
 * when there is nothing to tell.
 */
@Composable
fun briefingPhrases(briefing: Briefing): List<String>? {
    val parts =
        listOfNotNull(
            briefing.event?.let { eventText(it) },
            openText(doors = briefing.openDoors, windows = briefing.openWindows),
            lightsText(briefing),
        )
    if (parts.isEmpty()) return null
    return parts.dropLast(1).map { it + Formats.SEPARATOR } + stringResource(R.string.briefing_sentence, parts.last())
}

@Composable
private fun eventText(event: CalendarEvent): String {
    if (event.isAllDay) return stringResource(R.string.briefing_event_all_day, event.title)
    val context = LocalContext.current
    val zone = ZoneId.systemDefault()
    val isUnderWay = event.start <= Instant.now().toEpochMilli()
    val time = Instant.ofEpochMilli(if (isUnderWay) event.end else event.start).atZone(zone).toLocalTime()
    val shown = Formats.timeOfDay(time, LocalConfiguration.current.locales[0], DateFormat.is24HourFormat(context))
    return if (isUnderWay) {
        stringResource(R.string.briefing_event_until, event.title, shown)
    } else {
        stringResource(R.string.briefing_event, shown, event.title)
    }
}

@Composable
private fun openText(doors: List<String>, windows: List<String>): String? {
    val count = doors.size + windows.size
    return when {
        count == 0 -> null
        count == 1 -> stringResource(R.string.briefing_open_one, (doors + windows).single())
        windows.isEmpty() -> pluralStringResource(R.plurals.briefing_open_doors, count, count)
        doors.isEmpty() -> pluralStringResource(R.plurals.briefing_open_windows, count, count)
        else -> pluralStringResource(R.plurals.briefing_open_doors_windows, count, count)
    }
}

@Composable
private fun lightsText(briefing: Briefing): String? =
    when {
        !briefing.hasLights -> null
        briefing.lightsOn == 0 -> stringResource(R.string.briefing_lights_off)
        else -> pluralStringResource(id = R.plurals.briefing_lights_on, count = briefing.lightsOn, briefing.lightsOn)
    }
