package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.ha.EntityState
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AiTemplateTest {
    private val words = AiTemplate.Words(number = "number", numberIn = { "number in $it" }, time = "time", text = "text")

    private fun entity(id: String, state: String, attributes: String = "{}") =
        EntityState(id, state, Json.parseToJsonElement(attributes).jsonObject)

    private fun states(id: String, state: String, attributes: String = "{}") =
        AiTemplate.states(entity(id, state, attributes), words)

    @Test
    fun theTemplateNamesTheStatesAnEntityCanTake() {
        assertEquals("on, off", states("light.desk", "on"))
        assertEquals("heat, cool, off", states("climate.living", "heat", """{"hvac_modes":["heat","cool","off"]}"""))
        assertEquals("locked, unlocked, locking, unlocking, open, opening, jammed", states("lock.door", "unlocked"))
        assertEquals("number in °C", states("sensor.kitchen", "21.4", """{"unit_of_measurement":"°C"}"""))
        assertEquals("number", states("sensor.steps", "4321"))
        assertEquals("time", states("sensor.alarm", "2026-12-15T06:30:00+00:00", """{"device_class":"timestamp"}"""))
        assertEquals("time", states("scene.evening", "2026-12-14T18:00:00+00:00"))
        assertEquals("text", states("sensor.note", "Back at six"))
    }

    @Test
    fun aLineNeverCarriesWhatAnEntityShowsRightNow() {
        val people = entity("person.anna", "Dentist Dr. Weber", """{"friendly_name":"Anna","latitude":52.52}""")
        val line = AiTemplate.line(people, words, attributes = true)
        assertEquals("- person.anna | Anna | home, not_home, … | latitude", line)
        assertFalse(line.contains("Dentist"))
        assertFalse(AiTemplate.line(entity("sensor.code", "4711"), words, attributes = false).contains("4711"))
    }

    @Test
    fun longListsOfChoicesStayShortAndPlain() {
        val options = (1..20).joinToString(",", "[", "]") { "\"mode $it\"" }
        val shown = states("input_select.mode", "mode 3", """{"options":$options}""")
        assertEquals((1..12).joinToString(", ", postfix = ", …") { "mode $it" }, shown)
        assertEquals("a / b, c", states("select.odd", "a", """{"options":["a | b","","c"]}"""))
    }
}
