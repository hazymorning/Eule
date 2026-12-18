package io.github.hazymorning.malu.ha

import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.double
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class HomeReadsTest {
    private fun state(word: String, at: Double) = buildJsonObject {
        put("s", word)
        put("lu", at)
    }

    private fun past(id: String, states: List<JsonElement>) = buildJsonObject { put(id, JsonArray(states)) }

    private fun thinned(id: String, states: List<JsonElement>) = (HomeReads.thin(past(id, states)) as JsonObject)[id] as JsonArray

    @Test
    fun aShortPastStaysAsItIs() {
        val states = List(HomeReads.MOST_POINTS) { state("${20 + it % 7}", 1_700_000_000.0 + it * 60) }
        assertEquals(past("sensor.temperature", states), HomeReads.thin(past("sensor.temperature", states)))
    }

    @Test
    fun aLongPastOfNumbersKeepsItsHighsLowsAndGaps() {
        val states = List(43_200) { i ->
            val word = when (i) {
                20_000 -> "990.5"
                25_000 -> "-40"
                in 30_000..30_010 -> "unavailable"
                else -> (100 + 50 * sin(i / 2000.0)).toString()
            }
            state(word, 1_700_000_000.0 + i * 2)
        }
        val kept = thinned("sensor.power", states)
        assertTrue(kept.size <= HomeReads.MOST_POINTS)
        assertEquals(states.first(), kept.first())
        assertEquals(states.last(), kept.last())
        assertTrue(states[20_000] in kept)
        assertTrue(states[25_000] in kept)
        assertTrue(states[30_000] in kept)
        assertTrue(states[30_011] in kept)
        val times = kept.map { it.jsonObject.getValue("lu").jsonPrimitive.double }
        assertEquals(times.sorted(), times)
        val gaps = times.zipWithNext { a, b -> b - a }
        assertTrue(gaps.max() < 86_400.0 / 100)
    }

    @Test
    fun aLongPastOfNumbersThatOftenDropOutStaysWithinTheMost() {
        val states = List(60_480) { i ->
            val word = when {
                i == 20_000 -> "990.5"
                i == 30_000 -> "-40"
                i in 40_000 until 42_160 || i % 2 == 1 -> "unavailable"
                else -> (100 + 50 * sin(i / 3000.0)).toString()
            }
            state(word, 1_700_000_000.0 + i * 10)
        }
        val kept = thinned("sensor.flaky", states)
        assertTrue(kept.size <= HomeReads.MOST_POINTS)
        assertEquals(states.first(), kept.first())
        assertEquals(states.last(), kept.last())
        assertTrue(states[20_000] in kept)
        assertTrue(states[30_000] in kept)
        val end = kept.indexOf(states[42_160])
        assertTrue(end > 0)
        assertEquals(states[39_999], kept[end - 1])
        val times = kept.map { it.jsonObject.getValue("lu").jsonPrimitive.double }
        assertEquals(times.sorted(), times)
    }

    @Test
    fun aLongPastOfNumbersKeepsEveryGapEdgeThatFits() {
        val dropOuts = (0 until 375).map { 3_001 + it * 2 }.toSet()
        val states = List(6_048) { i ->
            state(if (i in dropOuts) "unavailable" else (20 + 5 * sin(i / 300.0)).toString(), 1_700_000_000.0 + i * 100)
        }
        val kept = thinned("sensor.flaky", states)
        assertTrue(kept.size <= HomeReads.MOST_POINTS)
        for (i in dropOuts) {
            assertTrue(states[i] in kept)
            assertTrue(states[i + 1] in kept)
        }
    }

    @Test
    fun aLongPastOfWordsKeepsEveryChangeThatFits() {
        val states = List(6_000) { i -> state(if (i / 5 % 2 == 0) "on" else "off", 1_700_000_000.0 + i * 10) }
        val changes = states.filterIndexed { i, item ->
            i == 0 || i == states.lastIndex || item.jsonObject["s"] != states[i - 1].jsonObject["s"]
        }
        assertEquals(changes, thinned("binary_sensor.motion", states).toList())
    }

    @Test
    fun aPastOfWordsThatChangedTooOftenKeepsEachBurstAndTheCalmBetween() {
        val start = 1_700_000_000.0
        val states = List(168 * 30) { i -> state(if (i % 2 == 0) "on" else "off", start + i / 30 * 3600 + i % 30 * 2) }
        val kept = thinned("binary_sensor.motion", states)
        assertTrue(kept.size <= HomeReads.MOST_POINTS)
        assertEquals(states.first(), kept.first())
        assertEquals(states.last(), kept.last())
        val past = kept.map { it.jsonObject.getValue("lu").jsonPrimitive.double to it.jsonObject.getValue("s").jsonPrimitive.content }
        assertEquals(past.sortedBy { it.first }, past)
        for (hour in 0 until 168) {
            val from = start + hour * 3600
            assertTrue(past.any { (at, word) -> word == "on" && at >= from && at < from + 60 })
            assertEquals("off", past.last { it.first <= from + 1800 }.second)
        }
    }

    @Test
    fun aLongPastOfNumbersComesFromTheStatisticsAsMeansAndMeterReadings() {
        val statistics = HaJson.parseToJsonElement(
            """
            {"sensor.kitchen":[{"start":1700000000000,"end":1700000300000,"mean":21.25},{"start":1700000300000,"end":1700000600000,"mean":null}],
             "sensor.energy":[{"start":1700000000000,"end":1700003600000,"state":1520.5}],
             "sensor.words":[]}
            """,
        ).jsonObject
        fun mean(value: Double) = buildJsonObject {
            put("s", value)
            put("lu", 1_700_000_000.0)
        }
        assertEquals(
            mapOf("sensor.kitchen" to JsonArray(listOf(mean(21.25))), "sensor.energy" to JsonArray(listOf(mean(1520.5)))),
            HomeReads.statesOf(statistics),
        )
        assertEquals(emptyMap<String, JsonArray>(), HomeReads.statesOf(null))
    }

    @Test
    fun anAttributesPastHoldsEachOfItsChangesInPlaceOfTheState() {
        fun heater(mode: String, action: String?, temperature: Double, at: Double, changed: Double? = null) = buildJsonObject {
            put("s", mode)
            put("a", buildJsonObject {
                if (action != null) put("hvac_action", action)
                put("current_temperature", temperature)
            })
            put("lu", at)
            if (changed != null) put("lc", changed)
        }
        val answer = past(
            "climate.bath",
            listOf(
                heater("heat", "idle", 19.5, 1.0),
                heater("heat", "idle", 19.7, 2.0),
                heater("heat", "heating", 19.7, 3.0),
                buildJsonObject {
                    put("s", "unavailable")
                    put("a", buildJsonObject {})
                    put("lu", 4.0)
                },
                heater("heat", "heating", 19.6, 5.0, changed = 4.5),
                heater("off", null, 19.6, 6.0),
            ),
        )
        val actions = HomeReads.pastOf("hvac_action", answer) as JsonObject
        assertEquals(
            past("climate.bath", listOf(state("idle", 1.0), state("heating", 3.0), state("unavailable", 4.0), state("heating", 5.0), state("unknown", 6.0))),
            actions,
        )
        val temperatures = (HomeReads.pastOf("current_temperature", answer) as JsonObject)["climate.bath"] as JsonArray
        assertEquals(listOf("19.5", "19.7", "unavailable", "19.6"), temperatures.map { it.jsonObject.getValue("s").jsonPrimitive.content })
    }
}
