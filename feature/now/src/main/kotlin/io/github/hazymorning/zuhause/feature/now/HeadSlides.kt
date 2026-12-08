package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.now.NowSlide
import io.github.hazymorning.zuhause.design.theme.Urgency
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.feature.weatherGlyph
import io.github.hazymorning.zuhause.feature.weatherTone
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import java.time.LocalDate

/**
 * The slides of Home's head out of [state], in [words], each under the key [turnableKeys] names it by: every entry,
 * the weather now and the weather ahead. A screen reader hears with each how many entries there are, from two.
 */
internal fun headSlides(state: NowState, words: NowWords, today: LocalDate): Map<String, NowSlide> {
    val count = state.entries.size.takeIf { it > 1 }?.let(words::count)
    val slides =
        state.entries.map { entry ->
            slide(
                key = entry.key,
                title = words.title(entry),
                parts = listOfNotNull(words.text(entry, state.now)),
                count = count,
                glyph = entryGlyph(entry.subject),
                tone = entryTone(entry.subject),
                urgency = entry.severity?.let(::urgencyOf),
            )
        }.toMutableList()
    val weather = state.weather
    if (weather != null) {
        slides +=
            slide(
                key = WEATHER_NOW,
                title = words.outside(),
                parts = words.weatherNow(weather, state.isWeatherUnavailable),
                count = count,
                glyph = weatherGlyph(weather.condition),
                tone = weatherTone(weather.condition, state.isWeatherUnavailable, weather.cloudCoverage),
            )
    }
    for (outlook in state.outlook) {
        val condition = outlook.shownCondition
        slides +=
            slide(
                key = aheadKey(outlook.ahead),
                title = words.ahead(outlook.ahead, today),
                parts = words.outlook(outlook),
                count = count,
                glyph = aheadGlyph(condition, outlook.isNight),
                tone = weatherTone(condition, isUnavailable = false),
            )
    }
    return slides.associateBy { it.key }
}

/**
 * The keys of what Home's head turns through in [state]: the critical entries alone where there are any, else every
 * entry, then the weather now and each part ahead.
 */
internal fun turnableKeys(state: NowState): List<String> {
    val critical = state.entries.filter { it.severity == Severity.Critical }
    if (critical.isNotEmpty()) return critical.map { it.key }
    val weather = if (state.weather == null) emptyList() else listOf(WEATHER_NOW)
    return state.entries.map { it.key } + weather + state.outlook.map { aheadKey(it.ahead) }
}

// A slide's text is its parts on one line; a screen reader reads its title, each part and the [count] of entries as a
// phrase of its own.
private fun slide(
    key: String,
    title: String,
    parts: List<String>,
    count: String?,
    glyph: Glyph,
    tone: WeatherTone,
    urgency: Urgency? = null,
): NowSlide =
    NowSlide(
        key = key,
        title = title,
        text = parts.joinToString(Formats.SEPARATOR).ifEmpty { null },
        glyph = glyph,
        description = (listOf(title) + parts + listOfNotNull(count)).joinToString(DESCRIPTION_SEPARATOR),
        tone = tone,
        urgency = urgency,
    )

/** How urgent an entry of [severity] looks: orange for a warning, red where it is critical. */
internal fun urgencyOf(severity: Severity): Urgency =
    when (severity) {
        Severity.Warning -> Urgency.Warning
        Severity.Critical -> Urgency.Critical
    }

/** The glyph of an entry that tells of [subject], on the disc of the head and of its row in the list. */
internal fun entryGlyph(subject: Subject): Glyph =
    when (subject) {
        is Subject.Note -> Glyph.Notification
        is Subject.Issue -> Glyph.Repair
        is Subject.Update -> Glyph.Update
        is Subject.Battery -> Glyph.BatteryLow
        is Subject.Frost -> Glyph.Frost
        is Subject.Alarm -> if (subject.kind == ControlKind.Moisture) Glyph.Leak else Glyph.Smoke
        is Subject.Open -> openGlyph(subject.kind)
        is Subject.Wet -> wetGlyph(subject.kind)
        is Subject.Group -> alikeGlyph(subject.alike)
    }

private fun openGlyph(kind: ControlKind): Glyph =
    when (kind) {
        ControlKind.Window -> Glyph.Window
        ControlKind.GarageDoor -> Glyph.Garage
        else -> Glyph.DoorOpen
    }

private fun wetGlyph(kind: WetKind): Glyph =
    when (kind) {
        WetKind.Rain -> Glyph.WeatherRainy
        WetKind.Snow -> Glyph.WeatherSnowy
        WetKind.Thunder -> Glyph.WeatherLightning
        WetKind.Hail -> Glyph.WeatherHail
    }

private fun alikeGlyph(alike: Alike): Glyph =
    when (alike) {
        Alike.Window -> Glyph.Window
        Alike.Door, Alike.Opening -> Glyph.DoorOpen
        Alike.GarageDoor -> Glyph.Garage
        Alike.Battery -> Glyph.BatteryLow
        Alike.Moisture -> Glyph.Leak
        Alike.Smoke, Alike.Gas, Alike.CarbonMonoxide -> Glyph.Smoke
    }

/** The tone of an entry's disc: the weather it tells of takes its tone, as the weather now does; else plain. */
internal fun entryTone(subject: Subject): WeatherTone =
    when (subject) {
        is Subject.Wet ->
            when (subject.kind) {
                WetKind.Rain -> WeatherTone.Rain
                WetKind.Snow, WetKind.Hail -> WeatherTone.Snow
                WetKind.Thunder -> WeatherTone.Thunderstorm
            }
        is Subject.Frost -> WeatherTone.Snow
        else -> WeatherTone.Plain
    }

// By night a sky with some clouds shows the moon behind them.
private fun aheadGlyph(condition: WeatherCondition?, isNight: Boolean): Glyph =
    if (isNight && condition == WeatherCondition.PartlyCloudy) {
        Glyph.WeatherPartlyCloudyNight
    } else {
        weatherGlyph(condition)
    }

private fun aheadKey(ahead: Ahead): String = "$AHEAD$ahead"

/** The key of the weather now among the slides of the head. */
internal const val WEATHER_NOW = "weather:now"

// The keys of the parts ahead begin with this.
private const val AHEAD = "weather:"

private const val DESCRIPTION_SEPARATOR = ", "
