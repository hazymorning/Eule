package io.github.hazymorning.balm

import android.net.ConnectivityManager
import android.os.SystemClock
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.By
import androidx.test.uiautomator.UiDevice
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import kotlin.math.abs

/**
 * The acceptance flow on a device, against the Home Assistant that testing/home-assistant/start.sh starts. The steps
 * build on each other in order, and each runs in a new app process, so each begins with a cold start.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class FlowTest {
    private val ha = HomeAssistant()

    @Test
    fun a_aFreshAppSignsInThroughTheLoginPageAndShowsExamples() = App().use { app ->
        app.find(By.res("server-address")).text = ha.url.toString()
        app.find(By.res("connect")).click()
        val fields = { app.device.findObjects(By.clazz("android.widget.EditText")).takeIf { it.size >= 2 } }
        // A letter typed before the tap has moved the focus would land in the field before.
        for ((index, text) in listOf(ha.username, ha.password).withIndex()) {
            eventually("login field ${index + 1}", 60_000) { fields()?.get(index)?.also { it.click() } }
            until("the focus in login field ${index + 1}") { fields()?.get(index)?.isFocused == true }
            app.type(text)
        }
        app.device.pressEnter()

        until("the examples on the dashboard", 120_000) { app.pageText(EXAMPLES) == "true" }
        val switch = app.pageText("document.querySelector('$TILE').dataset.entity")!!
        until("the example switch showing the state in Home Assistant") {
            app.pageText("document.querySelector('$TILE').dataset.state") == ha.state(switch)
        }
    }

    @Test
    fun b_textAttributeAndDataStateFollowAChangeWithinASecond() = App().use { app ->
        val id = DECORATIVE
        app.graph.library.add(BlockKind.MODULE, "Flow b", """<p id="b" data-entity="$id" title="{{ $id }}">{{ $id }}</p>""")
        val before = ha.state(id)
        until("module b showing $before") { app.shown("#b") == listOf(before, before, before) }

        val next = if (before == "on") "off" else "on"
        // The page notes the moment itself: a read from here waits for the app's main thread, which an emulator
        // without a GPU can hold for seconds while it draws a frame.
        app.page(
            "(() => { const e = document.querySelector('#b'); window.changedAt = 0; new MutationObserver(() => { " +
                "if (!window.changedAt && e.textContent === '$next' && e.getAttribute('title') === '$next' && " +
                "e.dataset.state === '$next') window.changedAt = Date.now(); }).observe(e, " +
                "{ attributes: true, characterData: true, childList: true, subtree: true }); return 0; })()",
        )
        val start = System.currentTimeMillis()
        ha.call("switch.turn_$next", id)
        until("module b showing $next", 5_000) { app.shown("#b") == listOf(next, next, next) }
        val took = app.pageText("String(window.changedAt)")!!.toLong() - start
        assertTrue("text, attribute and data-state took $took ms", took in 0..1_000)
    }

    @Test
    fun c_tappingTheSwitchAndMovingTheSliderChangeHomeAssistant() = App().use { app ->
        until("the example switch") { app.has(TILE) }
        val switch = app.pageText("document.querySelector('$TILE').dataset.entity")!!
        val before = ha.state(switch)
        app.tap(TILE)
        until("$switch switched in Home Assistant") { ha.state(switch) == if (before == "on") "off" else "on" }

        // The first slider in sight: a light's tile keeps its own out of sight, under the finger that drags across it.
        val slider = "input[type=range][data-entity]:not(.level)"
        val info = app.page(
            "(() => { const e = document.querySelector('$slider'); " +
                "return [e.dataset.entity, e.dataset.params, e.min, e.max, e.value]; })()",
        ).jsonArray.map { it.jsonPrimitive.content }
        val (id, params) = info
        val (min, max, value) = info.drop(2).map(String::toDouble)
        val key = HaJson.parseToJsonElement(params.replace("\$value", "0")).jsonObject.keys.single()
        val box = app.bounds(slider)
        val from = (value - min) / (max - min)
        val to = if (from < 0.5) 0.85 else 0.15
        val y = box.centerY()
        app.device.drag(box.left + (box.width() * from).toInt(), y, box.left + (box.width() * to).toInt(), y, 40)
        val sent = app.pageText("document.querySelector('$slider').value")!!.toDouble()
        assertTrue("the slider moved from $value to $sent", abs(sent - value) > (max - min) * 0.2)
        until("$id at $key $sent in Home Assistant") {
            val actual = ha.entity(id).getValue("attributes").jsonObject[key]?.jsonPrimitive?.doubleOrNull
            actual != null && abs(actual - sent) <= (max - min) * 0.01
        }
    }

    @Test
    fun d_aScriptReadsAndCallsThroughWindowHaButCannotReachTheToken() = App().use { app ->
        val id = AC
        val before = ha.state(id)
        val probe = app.graph.library.add(BlockKind.SCRIPT, "Flow d", PROBE_SCRIPT.replace("ENTITY", id))
        val report = eventually("the script's report") { app.pageText("document.body.dataset.report ?? null") }
        val result = HaJson.parseToJsonElement(report).jsonObject
        assertEquals(before, result.getValue("state").jsonPrimitive.content)
        assertEquals("true", result.getValue("called").jsonPrimitive.content)
        until("the script's action in Home Assistant") { ha.state(id) == if (before == "on") "off" else "on" }

        assertTrue(report, result.getValue("api").jsonPrimitive.content.startsWith("401"))
        val tokens = app.graph.tokens.load()!!
        val reachable = report + app.pageText("document.documentElement.outerHTML")
        assertFalse("the access token reached the page", reachable.contains(tokens.accessToken))
        assertFalse("the refresh token reached the page", reachable.contains(tokens.refreshToken))
        // Enabled, the probe would switch the air conditioner again with every later page load.
        app.graph.library.setEnabled(probe.id, false)
    }

    @Test
    fun e_anOpenPopupStaysOpenWhileAStateChanges() = App().use { app ->
        val id = DECORATIVE
        app.graph.library.add(
            BlockKind.MODULE,
            "Flow e",
            """<button id="e-open" popovertarget="e-popup">Open</button><div id="e-popup" popover><p id="e-state">{{ $id }}</p></div>""",
        )
        until("the popup button") { app.has("#e-open") }
        app.tap("#e-open")
        until("the popup open") { app.pageText(POPUP_OPEN) == "true" }

        val next = if (ha.state(id) == "on") "off" else "on"
        ha.call("switch.turn_$next", id)
        until("the popup showing $next") { app.pageText("document.querySelector('#e-state').textContent") == next }
        assertEquals("true", app.pageText(POPUP_OPEN))
    }

    @Test
    fun f1_aModuleBuiltInTheWorkshopAppearsOnTheDashboard() = App().use { app ->
        app.openSettings()
        app.find(By.res("open-module")).click()
        app.find(By.res("new-block")).click()
        app.find(By.res("card-own")).click()
        app.find(By.res("block-name")).text = "Flow f"
        app.find(By.res("confirm-name")).click()
        app.find(By.res("code")).text = """<p id="f">{{ $AC }} in the workshop</p>"""
        // Nothing applies before it is saved.
        app.find(By.res("save")).click()
        until("saved") { app.graph.library.library.value.blocks.any { it.content.contains("in the workshop") } }
        repeat(5) {
            if (!app.device.hasObject(By.res("open-settings"))) {
                app.device.pressBack()
                SystemClock.sleep(600)
            }
        }
        app.find(By.res("open-settings"))
        until("module f on the dashboard") {
            app.pageText("($READY && document.querySelector('#f')?.textContent) || null") == "${ha.state(AC)} in the workshop"
        }
    }

    @Test
    fun f2_theModuleIsStillThereAfterARestart() = App().use { app ->
        until("module f after the restart") {
            app.pageText("($READY && document.querySelector('#f')?.textContent) || null") == "${ha.state(AC)} in the workshop"
        }
    }

    @Test
    fun g1_theAppIsClosedAndTheNetworkGoesAway() {
        network(on = false)
    }

    @Test
    fun g2_aColdStartWithoutNetworkShowsTheLastValuesWithoutALoadingView() {
        val shown = try {
            App().use { app ->
                val end = SystemClock.elapsedRealtime() + 5_000
                var values: List<String?>? = null
                while (values == null) {
                    for (loading in LOADING) assertFalse("$loading on screen", app.device.hasObject(loading))
                    values = try {
                        app.page(SHOWN_VALUES).jsonArray.map { it.jsonPrimitive.contentOrNull }.takeIf { null !in it }
                    } catch (e: AssertionError) {
                        null
                    }
                    assertTrue("the last values within 5 s", values != null || SystemClock.elapsedRealtime() < end)
                }
                app.find(By.res("connection-hint"))
                values
            }
        } finally {
            network(on = true)
        }
        val expected = eventually("Home Assistant again") { listOf(ha.state(DECORATIVE), "${ha.state(AC)} in the workshop") }
        assertEquals(expected, shown)
    }

    private fun App.shown(selector: String) = page(
        "(() => { const e = $READY && document.querySelector('$selector'); " +
            "return e && [e.textContent, e.getAttribute('title'), e.dataset.state]; })()",
    ).let { if (it is JsonArray) it.map { value -> value.jsonPrimitive.contentOrNull } else null }

    private fun network(on: Boolean) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val device = UiDevice.getInstance(instrumentation)
        val word = if (on) "enable" else "disable"
        for (command in listOf("cmd connectivity airplane-mode ${if (on) "disable" else "enable"}", "svc wifi $word", "svc data $word")) {
            device.executeShellCommand(command)
        }
        val connectivity = instrumentation.targetContext.getSystemService(ConnectivityManager::class.java)
        until("the network ${if (on) "back" else "gone"}", 30_000) { (connectivity.activeNetwork != null) == on }
    }

    private companion object {
        const val DECORATIVE = "switch.decorative_lights"
        // The first tile that switches on the page itself, not in a closed sheet.
        const val TILE = "button.toggle[data-entity]:not([popover] *)"
        const val AC = "switch.ac"

        const val EXAMPLES = """String(document.documentElement.classList.contains("balm-ready")
            && document.querySelectorAll("section.module").length >= 3
            && document.querySelector("button.toggle[data-entity][data-action][data-state]") !== null
            && document.querySelector("input[type=range][data-entity][data-action][data-params]") !== null
            && document.querySelector("[popovertarget]") !== null
            && document.querySelector("[popover]") !== null
            && !document.body.innerText.includes("{{"))"""

        const val POPUP_OPEN = "String(document.querySelector('#e-popup').matches(':popover-open'))"

        const val SHOWN_VALUES = "$READY ? [document.querySelector('#b')?.textContent ?? null, " +
            "document.querySelector('#f')?.textContent ?? null] : [null, null]"

        val LOADING = listOf(
            By.res("dashboard-empty"),
            By.res("setup"),
            By.res("server-address"),
            By.clazz("android.widget.ProgressBar"),
        )

        // Everything a script could try for the login, and one state read and one action that it may do.
        const val PROBE_SCRIPT = """
(async () => {
  const id = "ENTITY";
  if (ha.state(id) === undefined) await new Promise((resolve) => ha.on(id, resolve));
  const report = { state: ha.state(id) };
  const tried = [
    Object.keys(window).filter((key) => /token|auth|hass|balm/i.test(key)).join(),
    Object.getOwnPropertyNames(window.ha).join(),
    document.cookie,
    JSON.stringify({ ...localStorage }),
    JSON.stringify({ ...sessionStorage }),
  ];
  for (const path of ["/api/states", "/auth/token", "/api/websocket", "/auth/providers"]) {
    try {
      const response = await fetch(path);
      const text = `${'$'}{response.status} ${'$'}{await response.text()}`;
      if (path === "/api/states") report.api = text;
      tried.push(text);
    } catch (error) {
      tried.push(String(error));
    }
  }
  report.tried = tried;
  try {
    await ha.call("switch.toggle", { entity_id: id });
    report.called = "true";
  } catch (error) {
    report.called = String(error);
  }
  document.body.dataset.report = JSON.stringify(report);
})();
"""
    }
}
