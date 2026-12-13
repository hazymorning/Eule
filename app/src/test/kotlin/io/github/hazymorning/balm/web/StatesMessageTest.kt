package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.ha.EntitySnapshot
import io.github.hazymorning.balm.ha.EntityState
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StatesMessageTest {
    private val on = EntityState("light.kitchen", "on")
    private val warm = EntityState("sensor.temperature", "21.5")
    private val shown = mapOf("light.kitchen" to on, "sensor.temperature" to warm)

    @Test
    fun onlyWhatChangedIsSent() {
        val snapshot = EntitySnapshot(entities = mapOf("light.kitchen" to on.copy(state = "off")), missing = setOf("switch.fan"))
        val message = HaJson.parseToJsonElement(PageHost.statesMessage(snapshot, shown, emptySet())!!).jsonObject
        assertEquals("states", message.getValue("t").jsonPrimitive.content)
        assertEquals(setOf("light.kitchen"), message.getValue("changed").jsonObject.keys)
        assertEquals("off", message.getValue("changed").jsonObject.getValue("light.kitchen").jsonObject.getValue("state").jsonPrimitive.content)
        assertEquals(listOf("sensor.temperature"), message.getValue("removed").jsonArray.map { it.jsonPrimitive.content })
        assertEquals(listOf("switch.fan"), message.getValue("missing").jsonArray.map { it.jsonPrimitive.content })
    }

    @Test
    fun theSameStatesSendNothing() {
        val missing = setOf("switch.fan")
        assertNull(PageHost.statesMessage(EntitySnapshot(entities = shown.toMap(), missing = missing.toSet()), shown, missing))
    }

    @Test
    fun missingIsLeftOutWhileItStaysTheSame() {
        val snapshot = EntitySnapshot(entities = shown + ("light.kitchen" to on.copy(state = "off")), missing = setOf("switch.fan"))
        val message = HaJson.parseToJsonElement(PageHost.statesMessage(snapshot, shown, setOf("switch.fan"))!!).jsonObject
        assertEquals(setOf("t", "changed", "removed"), message.keys)
    }
}
