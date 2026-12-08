package io.github.hazymorning.zuhause.sheet

import android.text.format.DateFormat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.hour
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.weather.ForecastHour
import io.github.hazymorning.zuhause.design.weather.ForecastRow
import io.github.hazymorning.zuhause.design.weather.HourlyForecast
import io.github.hazymorning.zuhause.feature.weatherGlyph
import io.github.hazymorning.zuhause.feature.weatherText
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.home.weatherDays
import io.github.hazymorning.zuhause.home.weatherNow
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

/**
 * The [weather] outside, under a head that tells it now ([weatherLine]): the wind and the humidity as the rows of a
 * group, each its name and its value as a device's readings stand, so that no value breaks however narrow the screen
 * or large the type; the hours ahead; then the days ahead from today on as the rows of a group, by their dates, as
 * Home shows them, so that a forecast made yesterday does not call yesterday today.
 */
@Composable
fun WeatherContent(weather: Weather) {
    val locale = LocalConfiguration.current.locales[0]
    val degrees = { value: Double? -> value?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER }
    val today = LocalDate.now()
    val days = weatherDays(weather, today, ZoneId.systemDefault()).take(Counts.forecastDays)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
        val readings = readings(weather)
        if (readings.isNotEmpty()) {
            SettingsGroup(
                rows =
                readings.map { (label, value) ->
                    @Composable { SettingsRow(label = label, value = value) }
                },
            )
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

// The wind and the humidity, each by its name, where the weather gives them, as most weather integrations do; nothing
// stands for a value it does not give.
@Composable
private fun readings(weather: Weather): List<Pair<String, String>> {
    val locale = LocalConfiguration.current.locales[0]
    return listOfNotNull(
        weather.windSpeed?.let { speed ->
            val wind = Formats.valueWithUnit(value = speed, unit = weather.windSpeedUnit, precision = 0, locale = locale)
            stringResource(R.string.weather_wind) to wind
        },
        weather.humidity?.let { humidity ->
            stringResource(R.string.weather_humidity) to Formats.percentage(humidity.roundToInt(), locale)
        },
    )
}

/**
 * The weather now in one line, as a sheet's head or a section's title tells it: "5° · Cloudy", or that it is out of
 * reach ([isUnavailable]).
 */
@Composable
fun weatherLine(weather: Weather, isUnavailable: Boolean): String {
    val days = weatherDays(weather, LocalDate.now(), ZoneId.systemDefault())
    return weatherNow(weather = weather, days = days, isUnavailable = isUnavailable).joinToString(Formats.SEPARATOR)
}
