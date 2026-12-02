package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.weather.ForecastRow
import io.github.hazymorning.zuhause.home.weatherText
import java.time.Instant
import java.time.ZoneId

/** The days ahead, from Home's weather card. */
@Composable
fun WeatherSheet(app: App, onDismiss: () -> Unit) {
    val weather by app.state.collectUiState { it.home?.weather }
    val shown = weather ?: return
    val locale = LocalConfiguration.current.locales[0]
    val zone = ZoneId.systemDefault()
    val degrees = { value: Double? -> value?.let { Formats.weatherTemperature(it, locale) } ?: Formats.UNKNOWN_NUMBER }
    Sheet(
        title = stringResource(R.string.weather_title),
        subtitle = weatherText(shown.condition)?.let { stringResource(it) },
        onDismiss = onDismiss,
    ) {
        shown.daily.forEachIndexed { index, day ->
            val weekday = Instant.ofEpochMilli(day.time).atZone(zone).dayOfWeek
            ForecastRow(
                day = if (index == 0) stringResource(R.string.weather_today) else Formats.weekday(weekday, locale),
                low = degrees(day.lowTemperature),
                high = degrees(day.temperature),
                isToday = index == 0,
                isLast = index == shown.daily.lastIndex,
            )
        }
    }
}
