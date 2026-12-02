package io.github.hazymorning.zuhause.design

import java.text.DateFormatSymbols
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

/**
 * An hour of the forecast: "18:00" when the phone is set to 24-hour ([is24Hour]), else the hour and the locale's
 * day-period marker after a plain space ("6 PM"), as [Formats.timeOfDay] has them.
 */
public fun Formats.hour(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
    val hour = time.truncatedTo(ChronoUnit.HOURS)
    if (is24Hour) return timeOfDay(hour, locale, is24Hour = true)
    val marker = DateFormatSymbols.getInstance(locale).amPmStrings[if (hour.hour < NOON) 0 else 1]
    return hours12.format(hour) + " " + marker
}

private val hours12: DateTimeFormatter = DateTimeFormatter.ofPattern("h", Locale.ROOT)

private const val NOON = 12
