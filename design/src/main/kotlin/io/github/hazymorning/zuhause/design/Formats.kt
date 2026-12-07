package io.github.hazymorning.zuhause.design

import android.icu.text.DateTimePatternGenerator
import android.icu.text.DisplayContext
import android.icu.text.RelativeDateTimeFormatter
import android.icu.text.RelativeDateTimeFormatter.RelativeDateTimeUnit as RelativeUnit
import android.icu.text.SimpleDateFormat
import android.icu.util.Calendar
import android.icu.util.ULocale
import java.math.BigDecimal
import java.math.RoundingMode
import java.text.DateFormatSymbols
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToLong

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
    private const val PERCENT = "%"
    private const val NOON = 12
    private const val SECONDS_A_MINUTE = 60
    private const val SECONDS_AN_HOUR = 3600
    private const val SECONDS_A_DAY = 86_400
    private const val MINUTES_AN_HOUR = 60
    private const val HOURS_A_DAY = 24
    private const val MILLIS_A_SECOND = 1000.0
    private const val NARROW_NO_BREAK_SPACE = "\u202F"
    private val HOUR_FIELDS = setOf('H', 'h', 'k', 'K')
    private val hours24: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.ROOT)
    private val hours12: DateTimeFormatter = DateTimeFormatter.ofPattern("h:mm", Locale.ROOT)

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

    /** A low before the high it runs to, in whole degrees without the degree sign: the "−3" of "−3 to 6°". */
    public fun weatherDegrees(value: Double, locale: Locale): String =
        number(value = value, decimals = 0, locale = locale)

    /** Brightness, position, volume, humidity, battery: a whole percent ("75%", German "75 %"). */
    public fun percentage(value: Int, locale: Locale): String = percentage(value = value.toDouble(), locale = locale)

    private fun percentage(value: Double, locale: Locale): String {
        val space = if (locale.language == Locale.GERMAN.language) NO_BREAK_SPACE else ""
        return number(value = value, decimals = 0, locale = locale) + space + PERCENT
    }

    /**
     * A value with the unit as Home Assistant sends it ("62.5 W", "640 ppm"). [precision] is Home
     * Assistant's display precision for the control, if it has one. Power from 10 000 W shows in kW;
     * a value in "%" is a whole percentage ("87%", German "87 %").
     */
    public fun valueWithUnit(value: Double, unit: String?, precision: Int?, locale: Locale): String {
        if (unit == PERCENT) return percentage(value = value, locale = locale)
        val decimals =
            precision ?: when {
                abs(value) >= HUNDRED -> 0
                abs(value) >= 1 -> 1
                else -> 2
            }
        val isKilowatts = unit == WATT && abs(value) >= KILOWATT_FROM
        val text =
            if (isKilowatts) {
                number(value = value / WATTS_PER_KILOWATT, decimals = 1, locale = locale)
            } else {
                number(value = value, decimals = decimals, locale = locale)
            }
        val shownUnit = if (isKilowatts) KILOWATT else unit
        return if (shownUnit.isNullOrEmpty()) text else text + NO_BREAK_SPACE + shownUnit
    }

    /**
     * A time of day: "18:32" when the phone is set to 24-hour ([is24Hour], from
     * `DateFormat.is24HourFormat`), else "6:32" and the locale's day-period marker after a plain
     * space ("6:32 PM"). Built from parts, so no narrow no-break space can occur.
     */
    public fun timeOfDay(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
        if (is24Hour) return hours24.format(time)
        val marker = DateFormatSymbols.getInstance(locale).amPmStrings[if (time.hour < NOON) 0 else 1]
        return hours12.format(time) + " " + marker
    }

    /**
     * A time within what plays, from its [seconds]: minutes and seconds ("3:07"), with the hours before them once it
     * runs that long ("1:02:07"), as every player writes it.
     */
    public fun playTime(seconds: Double): String {
        val whole = seconds.coerceAtLeast(0.0).toLong()
        val hours = whole / SECONDS_AN_HOUR
        val minutes = whole % SECONDS_AN_HOUR / SECONDS_A_MINUTE
        val rest = whole % SECONDS_A_MINUTE
        return if (hours > 0) {
            String.format(Locale.ROOT, "%d:%02d:%02d", hours, minutes, rest)
        } else {
            String.format(Locale.ROOT, "%d:%02d", minutes, rest)
        }
    }

    /**
     * The hour [time] falls in, as the phone writes the hour something begins: "14 Uhr", "9 Uhr", "2 PM", by the
     * clock the phone is set to ([is24Hour]); where the language writes an hour as a bare number, as English does in 24
     * hours, the time of day the hour begins ("14:00"). Never with a leading zero, nor a narrow no-break space.
     */
    public fun hour(time: LocalTime, locale: Locale, is24Hour: Boolean): String {
        val skeleton = if (is24Hour) "H" else "h"
        val pattern = DateTimePatternGenerator.getInstance(ULocale.forLocale(locale)).getBestPattern(skeleton)
        val start = time.withMinute(0).withSecond(0).withNano(0)
        if (pattern.all { it in HOUR_FIELDS || it.isWhitespace() }) return timeOfDay(start, locale, is24Hour)
        val calendar =
            Calendar.getInstance(ULocale.forLocale(locale)).apply {
                set(Calendar.HOUR_OF_DAY, start.hour)
                set(Calendar.MINUTE, 0)
            }
        return SimpleDateFormat(pattern, ULocale.forLocale(locale))
            .format(calendar.time)
            .replace(NARROW_NO_BREAK_SPACE, " ")
            .replace(Regex("""^0(?=\d\D)"""), "")
    }

    /** The word for now that heads what tells the present, as the language has it: "Now", German "Jetzt". */
    public fun now(locale: Locale): String =
        RelativeDateTimeFormatter.getInstance(ULocale.forLocale(locale))
            .format(RelativeDateTimeFormatter.Direction.PLAIN, RelativeDateTimeFormatter.AbsoluteUnit.NOW)
            .replaceFirstChar { it.titlecase(locale) }

    /**
     * How long ago [at] was, or how soon it comes, from [now], in short, by the nearest minute, hour or day, in words
     * where the language has them ("5 min ago", "in 2 hr", "yesterday", German "vor 5 Min.", "gestern"); null within
     * a minute, which a screen says in its own words, such as "just now".
     */
    public fun relativeTime(at: Instant, now: Instant, locale: Locale): String? {
        val seconds = ((at.toEpochMilli() - now.toEpochMilli()) / MILLIS_A_SECOND).roundToLong()
        val minutes = (seconds.toDouble() / SECONDS_A_MINUTE).roundToLong()
        val hours = (seconds.toDouble() / SECONDS_AN_HOUR).roundToLong()
        val (offset, unit) =
            when {
                abs(seconds) < SECONDS_A_MINUTE -> return null
                abs(minutes) < MINUTES_AN_HOUR -> minutes to RelativeUnit.MINUTE
                abs(hours) < HOURS_A_DAY -> hours to RelativeUnit.HOUR
                else -> (seconds.toDouble() / SECONDS_A_DAY).roundToLong() to RelativeUnit.DAY
            }
        val formatter =
            RelativeDateTimeFormatter.getInstance(
                ULocale.forLocale(locale),
                null,
                RelativeDateTimeFormatter.Style.SHORT,
                DisplayContext.CAPITALIZATION_NONE,
            )
        return formatter.format(offset.toDouble(), unit)
    }

    /**
     * A day as people name it from [today], at the start of a line: "Today" and "Tomorrow" ("Heute", "Morgen"), and
     * further off its weekday in full ("Wednesday").
     */
    public fun day(date: LocalDate, today: LocalDate, locale: Locale): String {
        val days = ChronoUnit.DAYS.between(today, date)
        if (abs(days) > 1) return date.dayOfWeek.getDisplayName(TextStyle.FULL_STANDALONE, locale)
        val formatter =
            RelativeDateTimeFormatter.getInstance(
                ULocale.forLocale(locale),
                null,
                RelativeDateTimeFormatter.Style.LONG,
                DisplayContext.CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE,
            )
        return formatter.format(days.toDouble(), RelativeUnit.DAY)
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
                isGroupingUsed = rounded(value = value, decimals = decimals) >= GROUPING_FROM
                groupingSize = GROUP
            }
        val text = format.format(abs(value))
        val isZero = text.none { it in '1'..'9' }
        return if (value < 0 && !isZero) MINUS + text else text
    }

    // The size of value as it is shown, so 9999.6 shown as "10,000" is grouped too.
    private fun rounded(value: Double, decimals: Int): Double =
        BigDecimal.valueOf(abs(value)).setScale(decimals, RoundingMode.HALF_UP).toDouble()
}
