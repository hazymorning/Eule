package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.now.NowChip
import io.github.hazymorning.zuhause.design.now.NowChipPlaceholder
import io.github.hazymorning.zuhause.design.now.NowSlide
import io.github.hazymorning.zuhause.design.theme.Urgency
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.feature.R as FeatureR
import io.github.hazymorning.zuhause.feature.now.R as NowR
import io.github.hazymorning.zuhause.feature.weatherGlyph
import io.github.hazymorning.zuhause.feature.weatherText
import io.github.hazymorning.zuhause.feature.weatherTone
import java.time.LocalTime

/** What Home's head tells in a render, as the block of what is going on now shows it. */
internal enum class HeadNow {
    /** Nothing asks for a look: the weather now, which turns with this evening's. */
    AtRest,

    /** Rain ahead while two windows are open, a warning, and a notification: two entries. */
    Warning,

    /** Smoke detected: a critical entry, which alone turns. */
    Alarm,
}

/** The end of Home's head in a render of [state]: what is going on now as [now] says, or its place while it loads. */
@Composable
internal fun HeadNowSpecimen(state: AppState, now: HeadNow = HeadNow.AtRest) {
    val weather = state.home?.weather
    if (state.layout == null || weather == null) {
        NowChipPlaceholder()
        return
    }
    val locale = LocalConfiguration.current.locales[0]
    val condition = weather.condition
    val weatherNow =
        NowSlide(
            key = "weather:now",
            title = Formats.now(locale),
            text =
            listOfNotNull(
                weatherText(condition)?.let { stringResource(it) },
                weather.temperature?.let { Formats.weatherTemperature(it, locale) },
            ).joinToString(Formats.SEPARATOR),
            glyph = weatherGlyph(condition),
            description = Formats.now(locale),
            tone = weatherTone(condition, isUnavailable = false, cloudCoverage = weather.cloudCoverage),
        )
    val evening =
        NowSlide(
            key = "weather:ThisEvening",
            title = stringResource(NowR.string.now_this_evening),
            text =
            listOf(
                stringResource(FeatureR.string.weather_cloudy),
                stringResource(NowR.string.now_range, "−1", "3"),
            ).joinToString(Formats.SEPARATOR),
            glyph = Glyph.WeatherCloudy,
            description = stringResource(NowR.string.now_this_evening),
            tone = WeatherTone.Cloudy,
        )
    val rainFrom = stringResource(NowR.string.now_rain_from, Formats.hour(RAIN_HOUR, locale, is24Hour = true))
    val rain =
        NowSlide(
            key = "wx:rain",
            title = rainFrom,
            text = pluralStringResource(NowR.plurals.now_windows, OPEN_WINDOWS, OPEN_WINDOWS),
            glyph = Glyph.WeatherRainy,
            description = rainFrom,
            tone = WeatherTone.Rain,
            urgency = Urgency.Warning,
        )
    val note =
        NowSlide(
            key = "s:parcel",
            title = stringResource(NowR.string.now_notification),
            text = PARCEL,
            glyph = Glyph.Notification,
            description = PARCEL,
        )
    val smoke =
        NowSlide(
            key = "smoke",
            title = SMOKE_DETECTOR,
            text = stringResource(FeatureR.string.card_alarm),
            glyph = Glyph.Smoke,
            description = SMOKE_DETECTOR,
            urgency = Urgency.Critical,
        )
    val slides =
        when (now) {
            HeadNow.AtRest -> listOf(weatherNow, evening)
            HeadNow.Warning -> listOf(rain, note, weatherNow, evening)
            HeadNow.Alarm -> listOf(smoke)
        }
    val count = if (now == HeadNow.Warning) 2 else 0
    NowChip(slide = slides.first(), slides = slides, count = count, onTurn = { _, _ -> }, onTap = {})
}

private val RAIN_HOUR = LocalTime.of(15, 0)
private const val OPEN_WINDOWS = 2
private const val PARCEL = "Paket ist angekommen"
private const val SMOKE_DETECTOR = "Rauchmelder Küche"
