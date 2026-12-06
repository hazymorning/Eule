package io.github.hazymorning.zuhause.sheet

import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Weather

/**
 * What the weather's sheet tells: the [homeName] the weather is of, and the [weather] outside, where the home has one,
 * which [isWeatherUnavailable] while its control is out of reach.
 */
data class WeatherSheetUiState(
    val homeName: String,
    val weather: Weather? = null,
    val isWeatherUnavailable: Boolean = false,
)

fun weatherSheetUiState(state: AppState): WeatherSheetUiState? {
    val home = state.home
    if (home == null || state.layout == null) return null
    val weather = home.weather
    return WeatherSheetUiState(
        homeName = home.name,
        weather = weather,
        isWeatherUnavailable = weather != null && home.states[weather.control] == ControlState.Unavailable,
    )
}
