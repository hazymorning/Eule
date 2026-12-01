package io.github.hazymorning.zuhause.home

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.component.ForecastDay
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import io.github.hazymorning.zuhause.design.R as DesignR

/** The weather block (screens 1.5): the weather now and the days from tomorrow. */
data class WeatherUiState(
    val condition: WeatherCondition?,
    val temperature: Double?,
    val forecast: List<ForecastDay>,
    val isUnavailable: Boolean,
)

/** The weather of [home] on [today], or null without a weather control. */
fun weatherUiState(home: Home, today: LocalDate, zone: ZoneId): WeatherUiState? {
    val weather = home.weather ?: return null
    val days =
        weather.daily.mapNotNull { forecast ->
            val date = Instant.ofEpochMilli(forecast.time).atZone(zone).toLocalDate()
            ForecastDay(
                day = date.dayOfWeek,
                icon = weatherIcon(forecast.condition),
                high = forecast.temperature,
                low = forecast.lowTemperature,
            ).takeIf { date.isAfter(today) }
        }
    return WeatherUiState(
        condition = weather.condition,
        temperature = weather.temperature,
        forecast = days,
        isUnavailable = home.states[weather.control] == ControlState.Unavailable,
    )
}

@DrawableRes
fun weatherIcon(condition: WeatherCondition?): Int =
    when (condition) {
        WeatherCondition.ClearNight -> DesignR.drawable.icon_weather_clear_night
        WeatherCondition.Cloudy -> DesignR.drawable.icon_weather_cloudy
        WeatherCondition.Exceptional -> DesignR.drawable.icon_weather_exceptional
        WeatherCondition.Fog -> DesignR.drawable.icon_weather_fog
        WeatherCondition.Hail -> DesignR.drawable.icon_weather_hail
        WeatherCondition.Lightning, WeatherCondition.LightningRainy -> DesignR.drawable.icon_weather_lightning
        WeatherCondition.PartlyCloudy -> DesignR.drawable.icon_weather_partly_cloudy
        WeatherCondition.Pouring -> DesignR.drawable.icon_weather_pouring
        WeatherCondition.Rainy -> DesignR.drawable.icon_weather_rainy
        WeatherCondition.Snowy -> DesignR.drawable.icon_weather_snowy
        WeatherCondition.SnowyRainy -> DesignR.drawable.icon_weather_sleet
        WeatherCondition.Sunny -> DesignR.drawable.icon_weather_sunny
        WeatherCondition.Windy, WeatherCondition.WindyVariant -> DesignR.drawable.icon_weather_windy
        null -> DesignR.drawable.icon_weather_unknown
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
