package io.github.hazymorning.zuhause.feature

import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Test

class WeatherLookTest {
    @Test
    fun `the weather turns plain while it is out of reach`() {
        assertEquals(WeatherTone.Rain, weatherTone(WeatherCondition.Rainy, isUnavailable = false))
        assertEquals(WeatherTone.Plain, weatherTone(WeatherCondition.Rainy, isUnavailable = true))
        assertEquals(WeatherTone.Plain, weatherTone(null, isUnavailable = false))
    }

    @Test
    fun `a weather without a tone of its own takes the nearest`() {
        assertEquals(WeatherTone.Snow, weatherTone(WeatherCondition.Hail, isUnavailable = false))
        assertEquals(WeatherTone.Rain, weatherTone(WeatherCondition.Pouring, isUnavailable = false))
        assertEquals(WeatherTone.Thunderstorm, weatherTone(WeatherCondition.LightningRainy, isUnavailable = false))
        assertEquals(WeatherTone.ClearNight, weatherTone(WeatherCondition.ClearNight, isUnavailable = false))
    }

    @Test
    fun `wind takes the tone of the clouds`() {
        assertEquals(WeatherTone.ClearDay, weatherTone(WeatherCondition.Windy, isUnavailable = false, 10.0))
        assertEquals(WeatherTone.PartlyCloudy, weatherTone(WeatherCondition.WindyVariant, isUnavailable = false, 50.0))
        assertEquals(WeatherTone.Cloudy, weatherTone(WeatherCondition.Windy, isUnavailable = false, 90.0))
        assertEquals(WeatherTone.Cloudy, weatherTone(WeatherCondition.WindyVariant, isUnavailable = false))
        assertEquals(WeatherTone.PartlyCloudy, weatherTone(WeatherCondition.Windy, isUnavailable = false))
    }
}
