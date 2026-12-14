package io.github.hazymorning.malu.web

import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import kotlinx.serialization.json.putJsonObject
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
    fun whateverTheLetterCase() {
        assertTrue(opensHome("Lock.unlock", none, target("LOCK.front_door")))
        assertTrue(opensHome("homeassistant.toggle", none, target("COVER.garage")))
    }

    @Test
    fun alsoWhereTheyStandDeeperInTheCall() {
        val states = buildJsonObject {
            putJsonObject("entities") {
                put("lock.front_door", "unlocked")
                put("light.hall", "on")
            }
        }
        assertTrue(opensHome("scene.apply", states, null))
    }

    @Test
    fun andWhereAnAreaOrGroupMayHoldThem() {
        assertTrue(opensHome("homeassistant.toggle", none, buildJsonObject { put("area_id", "garage") }))
        assertTrue(opensHome("homeassistant.turn_on", none, buildJsonObject { put("label_id", "outside") }))
        assertTrue(opensHome("homeassistant.toggle", none, target("group.garage_doors")))
        assertTrue(opensHome("homeassistant.turn_off", buildJsonObject { put("entity_id", "all") }, null))
    }

    @Test
    fun everythingElseRunsAsAScriptAsks() {
        assertFalse(opensHome("light.turn_on", none, target("light.hall")))
        assertFalse(opensHome("light.turn_off", none, buildJsonObject { put("area_id", "garage") }))
        assertFalse(opensHome("homeassistant.turn_off", none, target("light.hall", "switch.kettle")))
        assertFalse(opensHome("weather.get_forecasts", none, target("weather.home")))
        assertFalse(opensHome("notify.phone", buildJsonObject { put("message", "lock.front_door is open") }, null))
    }
}
