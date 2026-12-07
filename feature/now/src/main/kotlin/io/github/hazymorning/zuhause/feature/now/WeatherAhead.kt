package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.Forecast
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import io.github.hazymorning.zuhause.haclient.changedAt
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.roundToInt
import kotlin.time.Duration.Companion.hours

/** What the home's weather warns of now ([weatherWarnings]). */
internal fun NowInput.weatherWarnings(): Found {
    val weather = home.weather ?: return Found(emptyList(), emptySet())
    return weatherWarnings(weather, home.changedAt(weather.control), home.openWindows(), now)
}

/**
 * What [weather] warns of at [now], as people want to know it before they leave or go to bed: rain, snow, a
 * thunderstorm or hail within six hours, or falling now, since its condition changed ([since]), while [windows] are
 * open, which makes it a warning; and frost within eighteen hours where it is not freezing now. They come from the
 * hourly forecast; without a forecast there is none, and with one, both their keys are [Found.known].
 */
internal fun weatherWarnings(weather: Weather, since: Instant?, windows: Int, now: Instant): Found {
    if (weather.hourly.isEmpty() && weather.daily.isEmpty()) return Found(emptyList(), emptySet())
    val id = weather.control.value
    val known = setOf("wx:$id:wet", "wx:$id:frost")
    val now = now.toEpochMilli()
    val scale = Scale.of(weather)
    val hours = weather.hourly.filter { it.time + HOUR > now }
    val wet = { kind: WetKind, isNow: Boolean, chance: Int?, at: Long ->
        NowEntry(
            key = "wx:$id:wet",
            topic = NowTopic.Weather,
            subject = Subject.Wet(kind, isNow, chance, windows),
            severity = if (windows > 0) Severity.Warning else null,
            at = Instant.ofEpochMilli(at),
            isPast = isNow,
            ack = kind.name.lowercase() + if (windows > 0) " open" else "",
            isOnce = !isNow,
        )
    }
    val entries = mutableListOf<NowEntry>()
    if (weather.condition in WET) {
        val kind = wetKind(weather.condition, weather.temperature, scale)
        if (windows > 0) entries += wet(kind, true, null, since?.toEpochMilli() ?: now)
    } else {
        val hour = hours.firstOrNull { it.time < now + RAIN_AHEAD && it.isWet(scale) }
        if (hour != null) {
            val kind = wetKind(hour.condition, hour.temperature, scale)
            entries += wet(kind, false, hour.precipitationChance, maxOf(hour.time, now))
        }
    }
    val temperature = weather.temperature
    if (hours.isNotEmpty() && temperature != null && temperature > scale.freezing) {
        val ahead = hours.filter { it.time < now + FROST_AHEAD && it.temperature != null }
        val first = ahead.firstOrNull { checkNotNull(it.temperature) < scale.freezing }
        if (first != null) {
            entries +=
                NowEntry(
                    key = "wx:$id:frost",
                    topic = NowTopic.Weather,
                    subject = Subject.Frost(low = ahead.minOf { checkNotNull(it.temperature) }),
                    at = Instant.ofEpochMilli(maxOf(first.time, now)),
                    isPast = false,
                    ack = "frost",
                    isOnce = true,
                )
        }
    }
    return Found(entries, known)
}

/** A part of the days ahead that a slide at rest tells of, as people name it. */
internal sealed interface Ahead {
    data object ThisMorning : Ahead

    data object TomorrowMorning : Ahead

    data object ThisAfternoon : Ahead

    data object ThisEvening : Ahead

    data object Tonight : Ahead

    /** A whole day, from the morning to the night. */
    data class Day(val date: LocalDate) : Ahead
}

/**
 * The weather of a part of the days ahead: its [condition], wet first where it may rain, else the most common, and the
 * temperatures between [low] and [high], in whole degrees, where the forecast tells them; [isNight] for the night.
 */
internal data class Outlook(
    val ahead: Ahead,
    val condition: WeatherCondition?,
    val low: Int?,
    val high: Int?,
    val isNight: Boolean = false,
)

/**
 * What comes next of [weather] at [now] in [zone], in the words people use: the coming part of the day, and from the
 * evening on tomorrow, which the evening's slide tells instead of the morning's. A forecast of days alone tells today,
 * or tomorrow from the evening on.
 */
internal fun outlook(weather: Weather, now: Instant, zone: ZoneId): List<Outlook> {
    val here = now.atZone(zone)
    val today = here.toLocalDate()
    val isEvening = here.hour >= EVENING
    val at = { day: LocalDate, hour: Int -> day.atTime(hour, 0).atZone(zone).toInstant().toEpochMilli() }
    val millis = now.toEpochMilli()
    val periods = mutableListOf<Period>()
    val forecast: List<Forecast>
    val span: Long
    if (weather.hourly.isEmpty()) {
        forecast = weather.daily
        span = DAY
        val day = if (isEvening) today.plusDays(1) else today
        periods += Period(Ahead.Day(day), maxOf(at(day, 0), millis), at(day.plusDays(1), 0))
    } else {
        forecast = weather.hourly
        span = HOUR
        val parts =
            listOf(today, today.plusDays(1)).flatMap { day -> PARTS.map { (hour, part) -> Triple(day, hour, part) } }
        val starts = parts.map { (day, hour) -> at(day, hour) } + at(today.plusDays(2), PARTS.first().first)
        val next = parts.indices.first { starts[it] > millis }
        val (day, _, part) = parts[next]
        if (!(isEvening && day > today)) {
            val ahead =
                when (part) {
                    Part.Morning -> if (day == today) Ahead.ThisMorning else Ahead.TomorrowMorning
                    Part.Afternoon -> Ahead.ThisAfternoon
                    Part.Evening -> Ahead.ThisEvening
                    Part.Night -> Ahead.Tonight
                }
            periods += Period(ahead, starts[next], starts[next + 1], isNight = part == Part.Night)
        }
        val tomorrow = today.plusDays(1)
        if (isEvening) periods += Period(Ahead.Day(tomorrow), at(tomorrow, PARTS.first().first), at(tomorrow, NIGHT))
    }
    return periods.mapNotNull { period ->
        val slots = forecast.filter { it.time < period.end && it.time + span > period.start }
        if (slots.isEmpty()) return@mapNotNull null
        val temperatures = slots.flatMap { listOfNotNull(it.temperature, it.lowTemperature) }.map { it.roundToInt() }
        Outlook(
            ahead = period.ahead,
            condition = mainCondition(slots, Scale.of(weather)),
            low = temperatures.minOrNull(),
            high = temperatures.maxOrNull(),
            isNight = period.isNight,
        )
    }
}

// How many windows are open: windows of their own, not groups, as a sensor or a cover tells.
private fun Home.openWindows(): Int =
    controls.values.count { control ->
        control.kind == ControlKind.Window && control.includes.isEmpty() &&
            control.id.value.substringBefore('.') in WINDOW_DOMAINS && isOpen(control.id)
    }

// The weather's units: what counts as rain in its precipitation unit, as cold enough for snow and as freezing in its
// temperature unit.
private class Scale(val rain: Double, val snow: Double, val freezing: Double) {
    companion object {
        fun of(weather: Weather): Scale {
            val rain = if (weather.precipitationUnit == "in") RAIN_IN else RAIN_MM
            val isFahrenheit = weather.temperatureUnit == FAHRENHEIT
            return if (isFahrenheit) Scale(rain, SNOW_F, FREEZING_F) else Scale(rain, SNOW_C, 0.0)
        }
    }
}

private fun Forecast.isWet(scale: Scale): Boolean =
    condition in WET || (precipitation ?: 0.0) >= scale.rain || (precipitationChance ?: 0) >= LIKELY

private fun wetKind(condition: WeatherCondition?, temperature: Double?, scale: Scale): WetKind =
    when (condition) {
        WeatherCondition.Lightning, WeatherCondition.LightningRainy -> WetKind.Thunder
        WeatherCondition.Hail -> WetKind.Hail
        WeatherCondition.Snowy, WeatherCondition.SnowyRainy -> WetKind.Snow
        else -> if (temperature != null && temperature <= scale.snow) WetKind.Snow else WetKind.Rain
    }

// The wettest condition where any slot may be wet, else the most common one, the earliest of those as common.
private fun mainCondition(slots: List<Forecast>, scale: Scale): WeatherCondition? {
    val wet = slots.filter { it.isWet(scale) }
    if (wet.isNotEmpty()) {
        return WET_FIRST.firstOrNull { condition -> wet.any { it.condition == condition } } ?: WeatherCondition.Rainy
    }
    val counts = slots.mapNotNull { it.condition }.groupingBy { it }.eachCount()
    return counts.maxByOrNull { it.value }?.key
}

private class Period(val ahead: Ahead, val start: Long, val end: Long, val isNight: Boolean = false)

private enum class Part { Morning, Afternoon, Evening, Night }

// The parts of a day as people name them, by the hour they start.
private val PARTS = listOf(5 to Part.Morning, 12 to Part.Afternoon, 17 to Part.Evening, 22 to Part.Night)
private const val EVENING = 17
private const val NIGHT = 22

private val WET =
    setOf(
        WeatherCondition.Rainy, WeatherCondition.Pouring, WeatherCondition.Lightning, WeatherCondition.LightningRainy,
        WeatherCondition.Snowy, WeatherCondition.SnowyRainy, WeatherCondition.Hail,
    )

private val WET_FIRST =
    listOf(
        WeatherCondition.LightningRainy, WeatherCondition.Lightning, WeatherCondition.Hail, WeatherCondition.SnowyRainy,
        WeatherCondition.Snowy, WeatherCondition.Pouring, WeatherCondition.Rainy,
    )

private val WINDOW_DOMAINS = setOf("binary_sensor", "cover")

private val HOUR = 1.hours.inWholeMilliseconds
private val DAY = 24.hours.inWholeMilliseconds
private val RAIN_AHEAD = 6.hours.inWholeMilliseconds
private val FROST_AHEAD = 18.hours.inWholeMilliseconds

// A chance of precipitation from which an hour counts as wet, in percent.
private const val LIKELY = 60

// The least precipitation in an hour that counts as wet: a fifth of a millimetre, or a hundredth of an inch.
private const val RAIN_MM = 0.2
private const val RAIN_IN = 0.01

// Precipitation falls as snow at a degree above freezing and below.
private const val SNOW_C = 1.0
private const val SNOW_F = 34.0
private const val FREEZING_F = 32.0
private const val FAHRENHEIT = "°F"
