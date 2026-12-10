package io.github.hazymorning.zuhause.sheet

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.Weather

/**
 * The weather outside, while the home has one: its head tells it now, under the head how it feels, the hours and the
 * days ahead.
 */
@Composable
fun WeatherSheet(app: App, onDismiss: () -> Unit) {
    val state by app.state.collectUiState(::weatherSheetUiState)
    val shown = state
    val weather = shown?.weather
    if (shown == null || weather == null) {
        LaunchedEffect(Unit) { onDismiss() }
        return
    }
    Sheet(
        title = stringResource(R.string.weather_title),
        subtitle = weatherSubtitle(shown.homeName, weather, shown.isWeatherUnavailable),
        glyph = weatherGlyph(weather.condition),
        onDismiss = onDismiss,
    ) {
        WeatherContent(weather = weather)
    }
}

/**
 * The line under the title of the weather's sheet: the home, then the weather now, as a device's sheet tells its room
 * and its state.
 */
@Composable
fun weatherSubtitle(homeName: String, weather: Weather, isUnavailable: Boolean): String =
    listOf(homeName, weatherLine(weather, isUnavailable)).filter { it.isNotEmpty() }.joinToString(Formats.SEPARATOR)
