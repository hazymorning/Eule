package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.design.now.NowTurn
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Weather
import io.github.hazymorning.zuhause.haclient.WeatherCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Duration

class TurningTest {
    @Test
    fun `the head shows the first of what it turns through at once, the weather while no entry is known`() {
        val turning = Turning()
        assertNull(turning.pick(state(isKnown = false), NOW).wait)
        assertEquals(WEATHER_NOW, turning.shown)
        assertNull(turning.pick(state("a", "b"), NOW.plusSeconds(5)).wait)
        assertEquals("a", turning.shown)
    }

    @Test
    fun `an entry that comes first takes the place of the slide shown after that has shown two seconds`() {
        val turning = Turning()
        turning.pick(state(isKnown = false), NOW)
        val picked = turning.pick(state(old("a")), NOW.plusMillis(500))
        assertEquals(Duration.ofMillis(1500), picked.wait)
        assertEquals(WEATHER_NOW, turning.shown)
        turning.showPicked(NOW.plusSeconds(2))
        assertEquals("a", turning.shown)
        assertEquals(listOf(1, false), listOf(turning.step, turning.isSideways))
    }

    @Test
    fun `a slide that has gone gives way at once`() {
        val turning = Turning()
        turning.pick(state("a", "b"), NOW)
        assertNull(turning.pick(state("b"), NOW.plusMillis(100)).wait)
        assertEquals("b", turning.shown)
    }

    @Test
    fun `where an entry is critical, the critical entries alone turn`() {
        val turning = Turning()
        val smoke = entry("smoke", severity = Severity.Critical)
        val water = entry("water", severity = Severity.Critical)
        turning.pick(state(old("a"), smoke, water), NOW)
        assertEquals("smoke", turning.shown)
        turning.turn(1, NowTurn.Itself, NOW.plusSeconds(8))
        assertEquals("water", turning.shown)
        turning.turn(1, NowTurn.Itself, NOW.plusSeconds(16))
        assertEquals("smoke", turning.shown)
    }

    @Test
    fun `it turns onward and back around what it turns through, sideways after a swipe, and not with one slide`() {
        val turning = Turning()
        turning.pick(state("a", "b"), NOW)
        turning.turn(-1, NowTurn.Swipe, NOW.plusMillis(100))
        assertEquals(listOf(AHEAD, -1, true), listOf(turning.shown, turning.step, turning.isSideways))
        turning.turn(1, NowTurn.Step, NOW.plusMillis(200))
        assertEquals(listOf("a", 1, false), listOf(turning.shown, turning.step, turning.isSideways))
        val alone = Turning()
        alone.pick(NowState(entries = listOf(old("a")), isKnown = true, now = NOW), NOW)
        alone.turn(1, NowTurn.Itself, NOW.plusSeconds(8))
        assertEquals("a", alone.shown)
    }

    @Test
    fun `once turned, the slide shown stays as what is going on changes, until another entry comes first`() {
        val turning = Turning()
        turning.pick(state("a", "b"), NOW)
        turning.turn(1, NowTurn.Itself, NOW.plusSeconds(8))
        turning.pick(state("a", "b", "c"), NOW.plusSeconds(9))
        assertEquals("b", turning.shown)
        turning.pick(state("c", "a", "b"), NOW.plusSeconds(20))
        assertEquals("c", turning.shown)
    }

    @Test
    fun `what came within two minutes and was not there before is news, and the head turns to it`() {
        val turning = Turning()
        turning.pick(state(isKnown = false), NOW)
        assertNull(turning.pick(state(entry("a", at = minutes(-1))), NOW).news)
        turning.turn(1, NowTurn.Itself, NOW.plusSeconds(8))
        val fresh = entry("fresh", at = NOW.plusSeconds(8))
        val picked = turning.pick(state(old("a"), old("b"), fresh), NOW.plusSeconds(9))
        assertEquals("fresh", picked.news?.key)
        assertEquals(Duration.ofSeconds(1), picked.wait)
        turning.showPicked(NOW.plusSeconds(10))
        assertEquals("fresh", turning.shown)
        val late = turning.pick(state(old("a"), old("b"), fresh, old("late")), NOW.plusSeconds(30))
        assertNull(late.news)
        assertEquals("fresh", turning.shown)
    }

    @Test
    fun `a slide picked while the one shown must stay shows no more once a turn came first`() {
        val turning = Turning()
        turning.pick(state(isKnown = false), NOW)
        assertNotNull(turning.pick(state(old("a")), NOW.plusMillis(100)).wait)
        turning.turn(1, NowTurn.Swipe, NOW.plusMillis(200))
        assertEquals(AHEAD, turning.shown)
        turning.showPicked(NOW.plusSeconds(3))
        assertEquals(AHEAD, turning.shown)
    }

    // What is going on with entries under [keys], each long past, and the weather now and one part ahead.
    private fun state(vararg keys: String): NowState = state(*keys.map(::old).toTypedArray())

    private fun state(vararg entries: NowEntry, isKnown: Boolean = true): NowState =
        NowState(
            entries = entries.toList(),
            isKnown = isKnown,
            weather = WEATHER,
            outlook = listOf(Outlook(Ahead.ThisAfternoon, WeatherCondition.Cloudy, low = 2, high = 6)),
            now = NOW,
        )

    // An entry that came long ago, which is no news.
    private fun old(key: String): NowEntry = entry(key, at = minutes(-60))
}

private val WEATHER =
    Weather(
        control = ControlId("weather.home"),
        condition = WeatherCondition.Cloudy,
        temperature = 5.0,
        temperatureUnit = "°C",
        daily = emptyList(),
        hourly = emptyList(),
    )

private const val WEATHER_NOW = "weather:now"
private const val AHEAD = "weather:ThisAfternoon"
