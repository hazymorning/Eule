package io.github.hazymorning.zuhause.design

import android.text.format.DateFormat
import java.math.RoundingMode
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.abs

/**
 * Every number, unit and time the app shows (foundations 10), for the app locale (English or
 * German). Rounding is half away from zero; the minus is U+2212.
 */
public object Formats {
    /** Between the parts of one line: "21.3° · 1 light on". */
    public const val SEPARATOR: String = " · "

    /** In place of a number Home Assistant has no value for. */
    public const val UNKNOWN_NUMBER: String = "–"

    private const val DEGREE = "°"
    private const val MINUS = "\u2212"
    private const val NO_BREAK_SPACE = "\u00A0"
    private const val ZERO_WIDTH_SPACE = "\u200B"
    private const val WATT = "W"
    private const val KILOWATT = "kW"
    private const val KILOWATT_FROM = 10_000.0
    private const val WATTS_PER_KILOWATT = 1000.0
    private const val HUNDRED = 100.0
    private const val GROUPING_FROM = 10_000.0
    private const val GROUP = 3

    /**
     * An address that breaks only after a "." and before a ":" (components 8.17), never inside a
     * host label or the port: "homeassistant.local:8123" with an invisible break point at each.
     */
    public fun address(address: String): String =
        address
            .replace(oldValue = ".", newValue = ".$ZERO_WIDTH_SPACE")
            .replace(oldValue = ":", newValue = "$ZERO_WIDTH_SPACE:")

    /** Room temperature, climate current, temperature sensor: one decimal, always ("21.3°", "20.0°"). */
    public fun measuredTemperature(value: Double, locale: Locale): String =
        number(value = value, decimals = 1, locale = locale) + DEGREE

    /** Climate target: no decimals when whole, else one ("21°", "21.5°"). */
    public fun setTemperature(value: Double, locale: Locale): String {
        val decimals = if (value == Math.rint(value)) 0 else 1
        return number(value = value, decimals = decimals, locale = locale) + DEGREE
    }

    /** Weather now, highs and lows: no decimals ("5°", "−4°"). */
    public fun weatherTemperature(value: Double, locale: Locale): String =
        number(value = value, decimals = 0, locale = locale) + DEGREE

    /** Brightness, position, volume, humidity, battery: a whole percent ("75%", German "75 %"). */
    public fun percentage(value: Int, locale: Locale): String {
        val space = if (locale.language == Locale.GERMAN.language) NO_BREAK_SPACE else ""
        return number(value = value.toDouble(), decimals = 0, locale = locale) + space + "%"
    }

    /**
     * A value with the unit as Home Assistant sends it ("62.5 W", "640 ppm"). [precision] is Home
     * Assistant's display precision for the control, if it has one. Power from 10 000 W shows in kW.
     */
    public fun valueWithUnit(value: Double, unit: String?, precision: Int?, locale: Locale): String {
        if (unit == WATT && abs(value) >= KILOWATT_FROM) {
            return number(value = value / WATTS_PER_KILOWATT, decimals = 1, locale = locale) + NO_BREAK_SPACE + KILOWATT
        }
        val decimals =
            precision ?: when {
                abs(value) >= HUNDRED -> 0
                abs(value) >= 1 -> 1
                else -> 2
            }
        val text = number(value = value, decimals = decimals, locale = locale)
        return if (unit.isNullOrEmpty()) text else text + NO_BREAK_SPACE + unit
    }

    /**
     * A time of day in the locale's short form, 24-hour unless the phone is set to 12-hour
     * ([is24Hour], from `DateFormat.is24HourFormat`).
     */
    public fun timeOfDay(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
        val pattern = DateFormat.getBestDateTimePattern(locale, if (is24Hour) "Hm" else "hm")
        return DateTimeFormatter.ofPattern(pattern, locale).format(time)
    }

    /** A forecast day: the short stand-alone weekday without a trailing full stop ("Tue", "Di"). */
    public fun weekday(day: DayOfWeek, locale: Locale): String =
        day.getDisplayName(TextStyle.SHORT_STANDALONE, locale).removeSuffix(".")

    private fun number(value: Double, decimals: Int, locale: Locale): String {
        val symbols = DecimalFormatSymbols.getInstance(locale)
        val format =
            DecimalFormat("0", symbols).apply {
                minimumFractionDigits = decimals
                maximumFractionDigits = decimals
                roundingMode = RoundingMode.HALF_UP
                isGroupingUsed = abs(value) >= GROUPING_FROM
                groupingSize = GROUP
            }
        val text = format.format(abs(value))
        val isZero = text.none { it in '1'..'9' }
        return if (value < 0 && !isZero) MINUS + text else text
    }
}
