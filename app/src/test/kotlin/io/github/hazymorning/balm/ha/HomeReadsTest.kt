package io.github.hazymorning.balm.ha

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

/** A long past reaches a page thinned, in the shape a chart needs. */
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
        // A sensor that reports every two seconds for a day, with one spike, one dip and one gap.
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
        assertTrue(kept.size <= HomeReads.MOST_POINTS + 2)
        assertEquals(states.first(), kept.first())
        assertEquals(states.last(), kept.last())
        assertTrue(states[20_000] in kept)
        assertTrue(states[25_000] in kept)
        assertTrue(states[30_000] in kept)
        assertTrue(states[30_011] in kept)
        val times = kept.map { it.jsonObject.getValue("lu").jsonPrimitive.double }
        assertEquals(times.sorted(), times)
        // Every stretch of the day keeps a state: the line has no hole where the sensor had none.
        val gaps = times.zipWithNext { a, b -> b - a }
        assertTrue(gaps.max() < 86_400.0 / 100)
    }

    @Test
    fun aLongPastOfWordsKeepsEveryChange() {
        val states = List(6_000) { i -> state(if (i / 3 % 2 == 0) "on" else "off", 1_700_000_000.0 + i * 10) }
        val changes = states.filterIndexed { i, item ->
            i == 0 || i == states.lastIndex || item.jsonObject["s"] != states[i - 1].jsonObject["s"]
        }
        assertEquals(changes, thinned("binary_sensor.motion", states).toList())
    }
}
