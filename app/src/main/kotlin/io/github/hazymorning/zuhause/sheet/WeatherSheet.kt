package io.github.hazymorning.zuhause.sheet

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardGrid
import io.github.hazymorning.zuhause.design.hour
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.weather.ForecastHour
import io.github.hazymorning.zuhause.design.weather.ForecastRow
import io.github.hazymorning.zuhause.design.weather.HourlyForecast
import io.github.hazymorning.zuhause.design.weather.StatBox
import io.github.hazymorning.zuhause.design.weather.WeatherCard
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.home.weatherGlyph
import io.github.hazymorning.zuhause.home.weatherText
import java.time.Instant
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/** The weather sheet (light-sheet1), from Home's weather card. */
@Composable
fun WeatherSheet(app: App, onDismiss: () -> Unit) {
    val state by app.state.collectUiState { it.home?.takeIf { home -> home.weather != null } }
    val home = state
    if (home == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    Sheet(title = stringResource(R.string.weather_title), subtitle = home.name, onDismiss = onDismiss) {
        WeatherContent(home)
    }
}

/** Today in the atmospheric card, how it feels, the wind and the humidity, the hours ahead, then the days ahead. */
@Composable
fun WeatherContent(home: Home) {
    val weather = checkNotNull(home.weather)
    val locale = LocalConfiguration.current.locales[0]
    val degrees = { value: Double? -> value?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER }
    val isUnavailable = home.states[weather.control] == ControlState.Unavailable
    val degreesMeasured = { value: Double? ->
        value?.let { Formats.measuredTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER
    }
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.grid)) {
        WeatherCard(
            temperature = degreesMeasured(weather.temperature),
            glyph = weatherGlyph(weather.condition),
            condition =
            if (isUnavailable) {
                stringResource(R.string.connection_unreachable)
            } else {
                weatherText(weather.condition)?.let { stringResource(it) } ?: Formats.UNKNOWN_NUMBER
            },
            low = degrees(weather.low),
            high = degrees(weather.high),
        )
        val stats = stats(weather)
        CardGrid(count = stats.size, columns = stats.size, minColumn = Sizes.statColumn) { index, modifier ->
            StatBox(label = stats[index].first, value = stats[index].second, modifier = modifier)
        }
        val hours = hours(weather)
        if (hours.isNotEmpty()) HourlyForecast(hours = hours)
        Column {
            val days = weather.daily.take(Counts.forecastDays)
            days.forEachIndexed { index, day ->
                val weekday = Instant.ofEpochMilli(day.time).atZone(ZoneId.systemDefault()).dayOfWeek
                ForecastRow(
                    day = if (index == 0) stringResource(R.string.weather_today) else Formats.weekday(weekday, locale),
                    low = degrees(day.lowTemperature),
                    high = degrees(day.temperature),
                    isToday = index == 0,
                    isLast = index == days.lastIndex,
                )
            }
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
