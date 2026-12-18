package io.github.hazymorning.malu.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageGuardTest {
    @Test
    fun onTheDashboardEveryActionButAReadWaitsForInput() {
        val actions = listOf(
            "lock.unlock", "cover.open_cover", "alarm_control_panel.alarm_disarm", "valve.open_valve", "script.turn_on",
            "scene.turn_on", "automation.trigger", "switch.turn_on", "button.press", "remote.send_command",
            "homeassistant.restart", "recorder.purge", "light.turn_on", "conversation.process",
        )
        for (action in actions) {
            assertFalse(action, mayRun(action, preview = false, recentInput = false))
            assertTrue(action, mayRun(action, preview = false, recentInput = true))
        }
    }

    @Test
    fun thePreviewRunsOnlyReads() {
        for (action in listOf("light.turn_on", "lock.unlock", "script.turn_on")) {
            assertFalse(action, mayRun(action, preview = true, recentInput = true))
        }
        for (read in listOf("weather.get_forecasts", "calendar.get_events", "todo.get_items")) {
            assertTrue(read, mayRun(read, preview = true, recentInput = false))
            assertTrue(read, mayRun(read, preview = false, recentInput = false))
        }
    }
}
