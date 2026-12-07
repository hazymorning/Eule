package io.github.hazymorning.zuhause.feature

import androidx.annotation.StringRes
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.haclient.WeatherCondition

/** The glyph of [condition]; a cloud for an unknown one. */
public fun weatherGlyph(condition: WeatherCondition?): Glyph =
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
public fun weatherText(condition: WeatherCondition?): Int? =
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

/**
 * The tone of the weather now for [condition], plain while the weather is out of reach ([isUnavailable]) or not known.
 * A weather without a tone of its own takes the nearest: hail snow's, pouring rain rain's, the exceptional a
 * thunderstorm's. Wind tells nothing of the sky, so it takes the tone of the clouds the weather reports
 * ([cloudCoverage], in percent); where it reports none, Home Assistant's wind with clouds is cloudy and its wind alone
 * partly so.
 */
public fun weatherTone(
    condition: WeatherCondition?,
    isUnavailable: Boolean,
    cloudCoverage: Double? = null,
): WeatherTone =
    when {
        isUnavailable -> WeatherTone.Plain
        condition in windy && cloudCoverage != null -> cloudTone(cloudCoverage)
        else -> conditionTone(condition)
    }

private val windy = setOf(WeatherCondition.Windy, WeatherCondition.WindyVariant)

private fun conditionTone(condition: WeatherCondition?): WeatherTone =
    when (condition) {
        WeatherCondition.Sunny -> WeatherTone.ClearDay
        WeatherCondition.ClearNight -> WeatherTone.ClearNight
        WeatherCondition.PartlyCloudy -> WeatherTone.PartlyCloudy
        WeatherCondition.Cloudy, WeatherCondition.WindyVariant -> WeatherTone.Cloudy
        WeatherCondition.Fog -> WeatherTone.Fog
        WeatherCondition.Rainy, WeatherCondition.Pouring -> WeatherTone.Rain
        WeatherCondition.Snowy, WeatherCondition.SnowyRainy, WeatherCondition.Hail -> WeatherTone.Snow
        WeatherCondition.Lightning, WeatherCondition.LightningRainy, WeatherCondition.Exceptional ->
            WeatherTone.Thunderstorm
        WeatherCondition.Windy -> WeatherTone.PartlyCloudy
        null -> WeatherTone.Plain
    }

// The sky by how much of it the clouds cover, in eighths as weather services tell it: up to two clear, up to six
// partly cloudy, more cloudy. Wind tells no night, so a clear sky takes the day's tone.
private fun cloudTone(coverage: Double): WeatherTone =
    when {
        coverage <= CLEAR_SKY -> WeatherTone.ClearDay
        coverage <= BROKEN_SKY -> WeatherTone.PartlyCloudy
        else -> WeatherTone.Cloudy
    }

// The share of the sky, in percent, that clouds cover at most where it is clear (two eighths) and where it is partly
// cloudy (six eighths).
private const val CLEAR_SKY = 25.0
private const val BROKEN_SKY = 75.0
