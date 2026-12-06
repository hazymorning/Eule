package io.github.hazymorning.zuhause.home

import io.github.hazymorning.zuhause.design.theme.WeatherTone
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Forecast
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class WeatherDaysTest {
    private val zone = ZoneId.of("Europe/Berlin")
    private val today = LocalDate.of(2026, 12, 4)

    @Test
    fun `the days start today, however old the forecast, and reach at most two weeks ahead`() {
        val days = weatherDays(weather((-1..20).map { day(it) }), today, zone)
        assertEquals(today, days.first().date)
        assertEquals(14, days.size)
    }

    @Test
    fun `a day that tells no temperature is left out, as the last day of a forecast often is`() {
        val last = day(2).copy(temperature = null, lowTemperature = null)
        val days = weatherDays(weather(listOf(day(0), day(1).copy(lowTemperature = null), last)), today, zone)
        assertEquals(listOf(today, today.plusDays(1)), days.map { it.date })
    }

    @Test
    fun `bars tell the chance of rain where any day tells it, on a scale to 100 percent`() {
        val days = weatherDays(weather(listOf(day(0, chance = 90, amount = 5.2), day(1, amount = 0.4))), today, zone)
        assertEquals(listOf(0.9f, null), days.map { it.rain })
    }

    @Test
    fun `without any chance, bars tell the amount, full at a rainy day's`() {
        val days = weatherDays(weather(listOf(day(0, amount = 2.5), day(1, amount = 25.0), day(2))), today, zone)
        assertEquals(listOf(0.25f, 1f, null), days.map { it.rain })
    }

    @Test
    fun `an amount in inches fills as much as the same in millimetres`() {
        val inches = weather(listOf(day(0, amount = RAINY_DAY_MM / 2 / 25.4)), unit = "in")
        assertEquals(0.5f, weatherDays(inches, today, zone).single().rain!!, 0.001f)
    }

    @Test
    fun `fewer than three days are no forecast`() {
        assertFalse(isForecast(weatherDays(weather(listOf(day(0), day(1))), today, zone)))
        assertTrue(isForecast(weatherDays(weather(listOf(day(0), day(1), day(2))), today, zone)))
    }

    @Test
    fun `the card turns plain while the weather is out of reach`() {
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

    // The forecast of [offset] days from today, stamped at midnight, as Home Assistant sends a day.
    private fun day(offset: Int, chance: Int? = null, amount: Double? = null) =
        Forecast(
            time = today.plusDays(offset.toLong()).atStartOfDay(zone).toInstant().toEpochMilli(),
            condition = WeatherCondition.Cloudy,
            temperature = 6.0,
            lowTemperature = 1.5,
            precipitationChance = chance,
            precipitation = amount,
        )

    private fun weather(daily: List<Forecast>, unit: String = "mm") =
        Weather(
            control = ControlId("weather.home"),
            condition = WeatherCondition.Cloudy,
            temperature = 5.0,
            temperatureUnit = "°C",
            daily = daily,
            hourly = emptyList(),
            precipitationUnit = unit,
        )
}
