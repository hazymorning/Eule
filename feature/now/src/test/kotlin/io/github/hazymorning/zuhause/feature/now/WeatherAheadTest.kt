package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Forecast
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import io.github.hazymorning.zuhause.haclient.WeatherCondition.Cloudy
import io.github.hazymorning.zuhause.haclient.WeatherCondition.Rainy
import io.github.hazymorning.zuhause.haclient.WeatherCondition.Sunny
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

class WeatherAheadTest {
    @Test
    fun `rain within six hours tells when it starts and how likely it is, and warns while windows are open`() {
        val weather = weather(hourly = hours { if (it == 3) hour(it, Rainy, chance = 80) else hour(it) })
        val found = weatherWarnings(weather, since = null, windows = 0, now = NOW)
        assertEquals(setOf("wx:$WEATHER:wet", "wx:$WEATHER:frost"), found.known)
        val rain = found.entries.single()
        assertEquals(Subject.Wet(WetKind.Rain, isNow = false, chance = 80, openWindows = 0), rain.subject)
        assertEquals(
            listOf(minutes(180), false, true, null, "rain"),
            listOf(rain.at, rain.isPast, rain.isOnce, rain.severity, rain.ack),
        )
        val warning = weatherWarnings(weather, since = null, windows = 2, now = NOW).entries.single()
        assertEquals(listOf(Severity.Warning, "rain open"), listOf(warning.severity, warning.ack))
    }

    @Test
    fun `rain six hours away or more tells nothing yet`() {
        val weather = weather(hourly = hours { if (it == 6) hour(it, Rainy) else hour(it) })
        assertTrue(weatherWarnings(weather, since = null, windows = 0, now = NOW).entries.isEmpty())
    }

    @Test
    fun `an hour is wet by its condition, its amount or its chance, in the weather's units`() {
        fun kindIn(forecast: Forecast, make: (List<Forecast>) -> Weather = { weather(hourly = it) }): WetKind? {
            val wet = weatherWarnings(make(listOf(forecast)), null, 0, NOW).entries.singleOrNull()
            return (wet?.subject as? Subject.Wet)?.kind
        }
        assertEquals(WetKind.Rain, kindIn(hour(1, amount = 0.2)))
        assertEquals(WetKind.Rain, kindIn(hour(1, chance = 60)))
        assertEquals(null, kindIn(hour(1, amount = 0.1, chance = 50)))
        assertEquals(WetKind.Snow, kindIn(hour(1, Rainy, temperature = 0.5)))
        assertEquals(WetKind.Snow, kindIn(hour(1, WeatherCondition.Snowy, temperature = 3.0)))
        assertEquals(WetKind.Thunder, kindIn(hour(1, WeatherCondition.LightningRainy)))
        assertEquals(WetKind.Hail, kindIn(hour(1, WeatherCondition.Hail)))
        val imperial = { hourly: List<Forecast> ->
            weather(temperature = 40.0, hourly = hourly, unit = "°F", precipitationUnit = "in")
        }
        assertEquals(WetKind.Rain, kindIn(hour(1, amount = 0.01, temperature = 40.0), imperial))
        assertEquals(WetKind.Snow, kindIn(hour(1, Rainy, temperature = 34.0), imperial))
        assertEquals(WetKind.Rain, kindIn(hour(1, Rainy, temperature = 35.0), imperial))
    }

    @Test
    fun `rain falling now tells only while windows are open, since it began`() {
        val raining = weather(condition = Rainy, hourly = hours { hour(it, Rainy) })
        assertTrue(weatherWarnings(raining, since = minutes(-20), windows = 0, now = NOW).entries.isEmpty())
        val rain = weatherWarnings(raining, since = minutes(-20), windows = 1, now = NOW).entries.single()
        assertEquals(Subject.Wet(WetKind.Rain, isNow = true, chance = null, openWindows = 1), rain.subject)
        assertEquals(
            listOf(minutes(-20), true, false, Severity.Warning),
            listOf(rain.at, rain.isPast, rain.isOnce, rain.severity),
        )
    }

    @Test
    fun `frost within eighteen hours tells when it starts and how cold it gets, where it is not freezing now`() {
        val temperatures = mapOf(5 to 1.0, 10 to -1.5, 12 to -3.0, 20 to -6.0)
        val hourly = hours { hour(it, temperature = temperatures[it] ?: 2.0) }
        val frost = weatherWarnings(weather(temperature = 3.0, hourly = hourly), null, 0, NOW).entries.single()
        assertEquals(Subject.Frost(low = -3.0), frost.subject)
        assertEquals(
            listOf(minutes(600), false, true, "frost"),
            listOf(frost.at, frost.isPast, frost.isOnce, frost.ack),
        )
        assertTrue(weatherWarnings(weather(temperature = 0.0, hourly = hourly), null, 0, NOW).entries.isEmpty())
        val fahrenheit = weather(temperature = 36.0, hourly = hours { hour(it, temperature = 31.0) }, unit = "°F")
        assertEquals(Subject.Frost(low = 31.0), weatherWarnings(fahrenheit, null, 0, NOW).entries.single().subject)
    }

    @Test
    fun `without a forecast nothing is told or known, and days alone tell no hour`() {
        val none = weatherWarnings(weather(), null, 0, NOW)
        assertTrue(none.entries.isEmpty() && none.known.isEmpty())
        val days = weatherWarnings(weather(daily = listOf(day(0, Rainy))), null, 0, NOW)
        assertEquals(setOf("wx:$WEATHER:wet", "wx:$WEATHER:frost"), days.known)
        assertTrue(days.entries.isEmpty())
    }

    @Test
    fun `before noon the outlook tells the afternoon, its main weather and its range`() {
        val conditions = mapOf(12 to Sunny, 13 to Cloudy, 14 to Cloudy, 15 to Sunny, 16 to Cloudy)
        val hourly = hours { hour(it, conditions[clock(it)] ?: Rainy, temperature = 4.6 + clock(it) - 12) }
        assertEquals(
            listOf(Outlook(Ahead.ThisAfternoon, Cloudy, low = 5, high = 9)),
            outlook(weather(hourly = hourly), NOW, ZoneOffset.UTC),
        )
    }

    @Test
    fun `rain in any hour of a part makes it wet, the stormiest first`() {
        val stormy = mapOf(13 to Rainy, 15 to WeatherCondition.LightningRainy)
        val wet = hours { hour(it, stormy[clock(it)] ?: Sunny) }
        val stormiest = outlook(weather(hourly = wet), NOW, ZoneOffset.UTC).single()
        assertEquals(WeatherCondition.LightningRainy, stormiest.condition)
        val likely = hours { hour(it, Sunny, chance = if (clock(it) == 14) 70 else 0) }
        assertEquals(Rainy, outlook(weather(hourly = likely), NOW, ZoneOffset.UTC).single().condition)
    }

    @Test
    fun `the outlook names the part of the day ahead, and from the evening on tomorrow too`() {
        val hourly = hours(from = -12, count = 60) { hour(it) }
        fun outlookAt(time: String) = outlook(weather(hourly = hourly), Instant.parse(time), ZoneOffset.UTC)
        fun aheadAt(time: String) = outlookAt(time).map { it.ahead }
        val tomorrow = Ahead.Day(LocalDate.of(2026, 12, 8))
        assertEquals(listOf(Ahead.ThisMorning), aheadAt("2026-12-07T03:00:00Z"))
        assertEquals(listOf(Ahead.ThisAfternoon), aheadAt("2026-12-07T05:00:00Z"))
        assertEquals(listOf(Ahead.ThisEvening), aheadAt("2026-12-07T13:00:00Z"))
        assertEquals(listOf(Ahead.Tonight, tomorrow), aheadAt("2026-12-07T18:30:00Z"))
        assertEquals(listOf(tomorrow), aheadAt("2026-12-07T23:30:00Z"))
        assertTrue(outlookAt("2026-12-07T18:30:00Z").first().isNight)
    }

    @Test
    fun `a forecast of days alone tells today, or tomorrow from the evening on`() {
        val daily = listOf(day(0, Sunny, high = 6.4, low = -1.2), day(1, Rainy, high = 9.0, low = 3.0))
        assertEquals(
            listOf(Outlook(Ahead.Day(LocalDate.of(2026, 12, 7)), Sunny, low = -1, high = 6)),
            outlook(weather(daily = daily), NOW, ZoneOffset.UTC),
        )
        assertEquals(
            listOf(Outlook(Ahead.Day(LocalDate.of(2026, 12, 8)), Rainy, low = 3, high = 9)),
            outlook(weather(daily = daily), Instant.parse("2026-12-07T18:00:00Z"), ZoneOffset.UTC),
        )
    }

    private fun weather(
        condition: WeatherCondition? = Cloudy,
        temperature: Double? = 8.0,
        hourly: List<Forecast> = emptyList(),
        daily: List<Forecast> = emptyList(),
        unit: String = "°C",
        precipitationUnit: String = "mm",
    ) = Weather(
        control = ControlId(WEATHER),
        condition = condition,
        temperature = temperature,
        temperatureUnit = unit,
        daily = daily,
        hourly = hourly,
        precipitationUnit = precipitationUnit,
    )

    // The hour of the clock, in UTC, [hours] hours from now.
    private fun clock(hours: Int): Int = NOW.atOffset(ZoneOffset.UTC).hour + hours

    // The hourly forecast from the hour [from] hours from now on, [count] hours of it.
    private fun hours(from: Int = 0, count: Int = 24, make: (Int) -> Forecast): List<Forecast> =
        (from until from + count).map(make)

    // The forecast of the hour [hours] hours from now, by default a cloudy one at 8 degrees.
    private fun hour(
        hours: Int,
        condition: WeatherCondition? = Cloudy,
        temperature: Double? = 8.0,
        chance: Int? = null,
        amount: Double? = null,
    ) = Forecast(minutes(hours * 60L).toEpochMilli(), condition, temperature, null, chance, amount)

    // The forecast of the day [days] days from today, from its midnight in UTC.
    private fun day(days: Int, condition: WeatherCondition, high: Double = 8.0, low: Double = 2.0) =
        Forecast(MIDNIGHT.plus(Duration.ofDays(days.toLong())).toEpochMilli(), condition, high, low, null)
}

private const val WEATHER = "weather.home"
private val MIDNIGHT = Instant.parse("2026-12-07T00:00:00Z")
