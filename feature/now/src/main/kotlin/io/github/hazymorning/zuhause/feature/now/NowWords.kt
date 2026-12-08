package io.github.hazymorning.zuhause.feature.now

import android.content.res.Resources
import android.text.format.DateFormat
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.feature.R as FeatureR
import io.github.hazymorning.zuhause.feature.detectorText
import io.github.hazymorning.zuhause.feature.weatherText
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.util.Locale

/**
 * What the head and its list say of what is going on now, in the language of [resources], by the phone's [zone] and
 * its clock ([is24Hour]): each entry as a title over a text, the weather now, and the weather ahead.
 */
internal class NowWords(private val resources: Resources, private val zone: ZoneId, private val is24Hour: Boolean) {
    private val locale: Locale = resources.configuration.locales[0]

    /** What the entry is: a notification's title, a device's name, "Rain from 2 PM", "3 windows open". */
    fun title(entry: NowEntry): String =
        when (val subject = entry.subject) {
            is Subject.Note -> subject.title.ifEmpty { string(R.string.now_notification) }
            is Subject.Issue -> subject.repair.title
            is Subject.Update -> updateTitle(subject.update)
            is Subject.Battery -> subject.name
            is Subject.Alarm -> subject.name
            is Subject.Open -> subject.name
            is Subject.Wet -> wetTitle(subject, entry.at)
            is Subject.Frost -> string(R.string.now_frost_from, hour(entry.at))
            is Subject.Group -> plural(groupWords(subject.alike), subject.count)
        }

    /** What the entry says, or else how long ago it happened or until it is due ([time]). */
    fun text(entry: NowEntry, now: Instant): String? = said(entry) ?: time(entry, now)

    /**
     * When the entry happened or is due, from [now], in short: "5 min ago", "in 2 hr", "yesterday", within a minute
     * "just now" or "in a moment". One gone is never told as yet to come.
     */
    fun time(entry: NowEntry, now: Instant): String? {
        val at = entry.at ?: return null
        val shown = if (entry.isPast) minOf(at, now) else at
        return Formats.relativeTime(shown, now, locale)
            ?: string(if (shown.isAfter(now)) R.string.now_soon else R.string.now_just_now)
    }

    /** What the card at the end of Home's head is called, which heads its list: "Notices". */
    fun name(): String = string(R.string.now_name)

    /** "Outside", which heads the weather now. */
    fun outside(): String = string(R.string.now_outside)

    /** The day it is [now] where the phone is, from which the days ahead are named. */
    fun today(now: Instant): LocalDate = now.atZone(zone).toLocalDate()

    /**
     * The weather now in its parts, its weather in words before its temperature ("Cloudy", "5°"), as far as it tells
     * them; out of reach ([isUnavailable]), that it is.
     */
    fun weatherNow(weather: Weather, isUnavailable: Boolean): List<String> =
        if (isUnavailable) {
            listOf(string(FeatureR.string.connection_unreachable))
        } else {
            listOfNotNull(
                weatherText(weather.condition)?.let(::string),
                weather.temperature?.let { Formats.weatherTemperature(it, locale) },
            )
        }

    /** The part of the days ahead that [ahead] is, as people name it from [today]: "This evening", "Tomorrow". */
    fun ahead(ahead: Ahead, today: LocalDate): String =
        when (ahead) {
            Ahead.ThisMorning -> string(R.string.now_this_morning)
            Ahead.TomorrowMorning -> string(R.string.now_tomorrow_morning)
            Ahead.ThisAfternoon -> string(R.string.now_this_afternoon)
            Ahead.ThisEvening -> string(R.string.now_this_evening)
            Ahead.Tonight -> string(R.string.now_tonight)
            is Ahead.Day -> Formats.day(ahead.date, today, locale)
        }

    /**
     * The weather of a part ahead in its parts: its weather in words, then its temperatures ("Cloudy", "−1 to 3°").
     */
    fun outlook(outlook: Outlook): List<String> {
        val low = outlook.low
        val high = outlook.high
        val range =
            when {
                low == null || high == null -> null
                low == high -> Formats.weatherTemperature(high.toDouble(), locale)
                else ->
                    string(
                        R.string.now_range,
                        Formats.weatherDegrees(low.toDouble(), locale),
                        Formats.weatherDegrees(high.toDouble(), locale),
                    )
            }
        return listOfNotNull(weatherText(outlook.shownCondition)?.let(::string), range)
    }

    /** How many entries there are: "3 notices". */
    fun count(count: Int): String = plural(R.plurals.now_count, count)

    /** What the entry says beyond its title, where it says anything, such as a notification's message. */
    fun said(entry: NowEntry): String? =
        when (val subject = entry.subject) {
            is Subject.Note -> subject.message.ifEmpty { null }
            is Subject.Issue ->
                subject.repair.breaksIn?.let { string(R.string.now_breaks_in, it) }
                    ?: subject.repair.integration.ifEmpty { null }
            is Subject.Update ->
                subject.update.latest?.let { string(R.string.now_update_version, it) }
                    ?: string(R.string.now_update_available)
            is Subject.Battery -> subject.level?.let { Formats.percentage(it, locale) }
            is Subject.Alarm -> string(detectorText(subject.kind, isDetected = true))
            is Subject.Open -> string(detectorText(subject.kind, isDetected = true))
            is Subject.Wet ->
                when {
                    subject.openWindows > 0 -> plural(R.plurals.now_windows, subject.openWindows)
                    subject.chance != null -> string(R.string.now_chance, Formats.percentage(subject.chance, locale))
                    else -> null
                }
            is Subject.Frost -> string(R.string.now_low, Formats.weatherTemperature(subject.low, locale))
            is Subject.Group -> nameList(subject.places).ifEmpty { null }
        }

    // An update by its title, else by its name without the "update" Home Assistant names it with.
    private fun updateTitle(update: PendingUpdate): String =
        update.title
            ?: update.name.replace(TRAILING_UPDATE, "").ifEmpty { null }
            ?: string(R.string.now_update)

    private fun wetTitle(wet: Subject.Wet, at: Instant?): String =
        if (wet.isNow) {
            when (wet.kind) {
                WetKind.Rain -> string(R.string.now_rain_now)
                WetKind.Snow -> string(R.string.now_snow_now)
                WetKind.Thunder -> string(R.string.now_thunder_now)
                WetKind.Hail -> string(R.string.now_hail_now)
            }
        } else {
            val from =
                when (wet.kind) {
                    WetKind.Rain -> R.string.now_rain_from
                    WetKind.Snow -> R.string.now_snow_from
                    WetKind.Thunder -> R.string.now_thunder_from
                    WetKind.Hail -> R.string.now_hail_from
                }
            string(from, hour(at))
        }

    // The hour [at] falls in, as the phone writes it: "2 PM", "14 Uhr".
    private fun hour(at: Instant?): String =
        at?.let { Formats.hour(it.atZone(zone).toLocalTime(), locale, is24Hour) } ?: Formats.UNKNOWN_NUMBER

    private fun string(@StringRes id: Int, vararg values: Any): String = resources.getString(id, *values)

    private fun plural(@PluralsRes id: Int, count: Int): String = resources.getQuantityString(id, count, count)
}

/** The words of what is going on now in the phone's language, by its zone and its clock, anew as those change. */
@Composable
internal fun rememberNowWords(): NowWords {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    val is24Hour = DateFormat.is24HourFormat(context)
    return remember(context, configuration, is24Hour) { NowWords(context.resources, ZoneId.systemDefault(), is24Hour) }
}

/** The condition a part ahead shows: by night a clear sky is clear, not sunny. */
internal val Outlook.shownCondition: WeatherCondition?
    get() = if (isNight && condition == WeatherCondition.Sunny) WeatherCondition.ClearNight else condition

@PluralsRes
private fun groupWords(alike: Alike): Int =
    when (alike) {
        Alike.Window -> R.plurals.now_windows
        Alike.Door -> R.plurals.now_doors
        Alike.GarageDoor -> R.plurals.now_garage_doors
        Alike.Opening -> R.plurals.now_openings
        Alike.Battery -> R.plurals.now_batteries
        Alike.Moisture -> R.plurals.now_water_alarms
        Alike.Smoke -> R.plurals.now_smoke_alarms
        Alike.Gas -> R.plurals.now_gas_alarms
        Alike.CarbonMonoxide -> R.plurals.now_co_alarms
    }

// The word "update" at the end of an update's name, as Home Assistant names an update "Shelly Plug Firmware update".
private val TRAILING_UPDATE = Regex("""\s*\bupdate$""", RegexOption.IGNORE_CASE)
