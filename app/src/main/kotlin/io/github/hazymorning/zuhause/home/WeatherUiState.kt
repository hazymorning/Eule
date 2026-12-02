package io.github.hazymorning.zuhause.home

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.WeatherCondition

/** Today's weather as Home's card shows it: now, how it feels, and the day's low and high. */
data class WeatherUiState(
    val condition: WeatherCondition?,
    val temperature: Double?,
    val apparentTemperature: Double?,
    val low: Double?,
    val high: Double?,
    val isUnavailable: Boolean,
)

/** The weather of [home], or null without a weather control. */
fun weatherUiState(home: Home): WeatherUiState? {
    val weather = home.weather ?: return null
    return WeatherUiState(
        condition = weather.condition,
        temperature = weather.temperature,
        apparentTemperature = weather.apparentTemperature,
        low = weather.low,
        high = weather.high,
        isUnavailable = home.states[weather.control] == ControlState.Unavailable,
    )
}

fun weatherGlyph(condition: WeatherCondition?): Glyph =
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
fun weatherText(condition: WeatherCondition?): Int? =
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
