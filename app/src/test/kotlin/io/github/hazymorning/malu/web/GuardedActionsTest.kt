package io.github.hazymorning.malu.web

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GuardedActionsTest {
    private val none = JsonObject(emptyMap())
    private fun target(vararg ids: String) = buildJsonObject { putJsonArray("entity_id") { ids.forEach { add(JsonPrimitive(it)) } } }

    @Test
    fun locksAlarmsCoversAndValvesWaitForATouch() {
        assertTrue(opensHome("lock.unlock", none, target("lock.front_door")))
        assertTrue(opensHome("alarm_control_panel.alarm_disarm", none, null))
        assertTrue(opensHome("cover.open_cover", none, target("cover.garage")))
        assertTrue(opensHome("valve.open_valve", none, target("valve.main_water")))
    }

    @Test
    fun soDoActionsOfOtherDomainsThatNameThem() {
        assertTrue(opensHome("homeassistant.turn_on", none, target("light.hall", "cover.garage")))
        assertTrue(opensHome("homeassistant.toggle", buildJsonObject { put("entity_id", "light.hall, lock.door") }, null))
    }

    @Test
    fun everythingElseRunsAsAScriptAsks() {
        assertFalse(opensHome("light.turn_on", none, target("light.hall")))
        assertFalse(opensHome("homeassistant.turn_off", none, target("light.hall", "switch.kettle")))
        assertFalse(opensHome("weather.get_forecasts", none, target("weather.home")))
    }
}
