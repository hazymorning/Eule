package io.github.hazymorning.zuhause.sheet

import android.text.format.DateFormat
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.hour
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.weather.ForecastHour
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.weather.ForecastRow
import io.github.hazymorning.zuhause.design.weather.HourlyForecast
import io.github.hazymorning.zuhause.design.weather.StatBox
import io.github.hazymorning.zuhause.design.weather.WeatherNow
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import io.github.hazymorning.zuhause.home.weatherDays
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * The [weather] outside: now, with today's low and high, how it feels, the wind and the humidity, the hours ahead, then
 * the days ahead from today on as the rows of a group, by their dates, as Home shows them, so that a forecast made
 * yesterday does not call yesterday today; while its control cannot be reached ([isUnavailable]) it says so in the place of the condition.
 */
@Composable
fun WeatherContent(weather: Weather, isUnavailable: Boolean) {
    val locale = LocalConfiguration.current.locales[0]
    val degrees = { value: Double? -> value?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER }
    val degreesMeasured = { value: Double? ->
        value?.let { Formats.measuredTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER
    }
    val today = LocalDate.now()
    val days = weatherDays(weather, today, ZoneId.systemDefault()).take(Counts.forecastDays)
    val todays = days.firstOrNull()?.takeIf { it.date == today }?.forecast
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        WeatherNow(
            temperature = degreesMeasured(weather.temperature),
            glyph = weatherGlyph(weather.condition),
            condition =
            if (isUnavailable) {
                stringResource(R.string.connection_unreachable)
            } else {
                weatherText(weather.condition)?.let { stringResource(it) } ?: Formats.UNKNOWN_NUMBER
            },
            low = degrees(todays?.lowTemperature),
            high = degrees(todays?.temperature),
        )
        val stats = stats(weather)
        CardGrid(count = stats.size, columns = stats.size, minColumn = Sizes.statColumn) { index, modifier ->
            StatBox(label = stats[index].first, value = stats[index].second, modifier = modifier)
        }
        val hours = hours(weather)
        if (hours.isNotEmpty()) HourlyForecast(hours = hours)
        val todayName = stringResource(R.string.weather_today)
        if (days.isNotEmpty()) {
            SettingsGroup(
                rows =
                days.map { day ->
                    @Composable {
                        val isToday = day.date == today
                        ForecastRow(
                            day = if (isToday) todayName else Formats.weekday(day.date.dayOfWeek, locale),
                            low = degrees(day.forecast.lowTemperature),
                            high = degrees(day.forecast.temperature),
                            isToday = isToday,
                        )
                    }
                },
            )
        }
    }
}

// The hourly forecast from the hour now on, which the client follows by its own subscription, for the day ahead.
@Composable
private fun hours(weather: Weather): List<ForecastHour> {
    val locale = LocalConfiguration.current.locales[0]
    val is24Hour = DateFormat.is24HourFormat(LocalContext.current)
    val zone = ZoneId.systemDefault()
    val thisHour =
        ZonedDateTime
            .now(zone)
            .truncatedTo(ChronoUnit.HOURS)
            .toInstant()
            .toEpochMilli()
    val ahead = weather.hourly.filter { it.time >= thisHour }.take(Counts.forecastHours)
    val now = stringResource(R.string.weather_now)
    return ahead.map { hour ->
        val time = Instant.ofEpochMilli(hour.time).atZone(zone).toLocalTime()
        ForecastHour(
            hour = if (hour.time == thisHour) now else Formats.hour(time, locale, is24Hour),
            glyph = weatherGlyph(hour.condition),
            condition = weatherText(hour.condition)?.let { stringResource(it) },
            temperature = hour.temperature?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER,
        )
    }
}

@Composable
private fun stats(weather: Weather): List<Pair<String, String>> {
    val locale = LocalConfiguration.current.locales[0]
    val unknown = Formats.UNKNOWN_NUMBER
    return listOf(
        stringResource(R.string.weather_feels) to
            (weather.apparentTemperature?.let { Formats.weatherTemperature(it, locale) } ?: unknown),
        stringResource(R.string.weather_wind) to
            (
                weather.windSpeed?.let {
                    Formats.valueWithUnit(value = it, unit = weather.windSpeedUnit, precision = 0, locale = locale)
                } ?: unknown
                ),
        stringResource(R.string.weather_humidity) to
            (weather.humidity?.let { Formats.percentage(it.roundToInt(), locale) } ?: unknown),
    )
}

/** The glyph of [condition]; a cloud for an unknown one. */
internal fun weatherGlyph(condition: WeatherCondition?): Glyph =
    when (condition) {
        WeatherCondition.ClearNight -> Glyph.WeatherClearNight
        WeatherCondition.Cloudy -> Glyph.WeatherCloudy
        WeatherCondition.Exceptional -> Glyph.WeatherExceptional
        WeatherCondition.Fog -> Glyph.WeatherFog
        WeatherCondition.Hail -> Glyph.WeatherHail
        WeatherCondition.Lightning, WeatherCondition.LightningRainy -> Glyph.WeatherLightning
        WeatherCondition.PartlyCloudy -> Glyph.WeatherPartlyCloudy
        WeatherCondition.Pouring -> Glyph.WeatherPouring
        WeatherCondition.Rainy -> Glyph.WeatherRainy
        WeatherCondition.Snowy, WeatherCondition.SnowyRainy -> Glyph.WeatherSnowy
        WeatherCondition.Sunny -> Glyph.WeatherSunny
        WeatherCondition.Windy, WeatherCondition.WindyVariant -> Glyph.WeatherWindy
        null -> Glyph.WeatherCloudy
    }

/** The condition in words; null for an unknown condition, which shows as "–". */
@StringRes
internal fun weatherText(condition: WeatherCondition?): Int? =
    when (condition) {
        WeatherCondition.ClearNight -> R.string.weather_clear_night
        WeatherCondition.Cloudy -> R.string.weather_cloudy
        WeatherCondition.Exceptional -> R.string.weather_exceptional
        WeatherCondition.Fog -> R.string.weather_fog
        WeatherCondition.Hail -> R.string.weather_hail
        WeatherCondition.Lightning -> R.string.weather_lightning
        WeatherCondition.LightningRainy -> R.string.weather_lightning_rainy
        WeatherCondition.PartlyCloudy -> R.string.weather_partly_cloudy
        WeatherCondition.Pouring -> R.string.weather_pouring
        WeatherCondition.Rainy -> R.string.weather_rainy
        WeatherCondition.Snowy -> R.string.weather_snowy
        WeatherCondition.SnowyRainy -> R.string.weather_snowy_rainy
        WeatherCondition.Sunny -> R.string.weather_sunny
        WeatherCondition.Windy -> R.string.weather_windy
        WeatherCondition.WindyVariant -> R.string.weather_windy_variant
        null -> null
    }
