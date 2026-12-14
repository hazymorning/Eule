package io.github.hazymorning.balm

import android.net.ConnectivityManager
import android.os.Build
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
import org.junit.Assume.assumeTrue
import org.junit.FixMethodOrder
import org.junit.Test
import org.junit.runner.RunWith
import org.junit.runners.MethodSorters
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Runs against the Home Assistant from testing/home-assistant/start.sh. The steps build on each other in name order,
 * and each starts the app cold in a new process.
 */
@RunWith(AndroidJUnit4::class)
@FixMethodOrder(MethodSorters.NAME_ASCENDING)
class FlowTest {
    private val ha = HomeAssistant()

    @Test
    fun a_aFreshAppSignsInThroughTheLoginPageAndShowsExamples(): Unit = App().use { app ->
        app.find(By.res("server-address")).text = ha.url.toString()
        app.find(By.res("connect")).click()
        val fields = { app.findAll(By.clazz("android.widget.EditText")).takeIf { it.size >= 2 } }
        // Typing before the focus has moved would land in the previous field.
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
    fun b_textAttributeAndDataStateFollowAChangeWithinASecond(): Unit = App().use { app ->
        val id = DECORATIVE
        app.graph.library.add(BlockKind.MODULE, "Flow b", """<p id="b" data-entity="$id" title="{{ $id }}">{{ $id }}</p>""")
        val first = ha.state(id)
        until("module b showing $first") { app.shown("#b") == listOf(first, first, first) }
        // Right after a cold start the app is still busy with its first screens, which on an emulator without a GPU
        // holds its main thread for seconds; the first change only waits that out, the one after it is measured.
        val before = if (first == "on") "off" else "on"
        ha.call("switch.turn_$before", id)
        until("module b showing $before", 20_000) { app.shown("#b") == listOf(before, before, before) }

        val next = if (before == "on") "off" else "on"
        // The first change can arrive before the emulator starts on the page's first frame; the measured one waits
        // until the app is at rest.
        app.rest()
        // The page records the moment itself: a read from here waits for the main thread, which an emulator without a
        // GPU can block for seconds.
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
    fun c_tappingTheSwitchAndMovingTheSliderChangeHomeAssistant(): Unit = App().use { app ->
        until("the example switch") { app.has(TILE) }
        val switch = app.pageText("document.querySelector('$TILE').dataset.entity")!!
        val before = ha.state(switch)
        app.tap(TILE)
        until("$switch switched in Home Assistant") { ha.state(switch) == if (before == "on") "off" else "on" }

        // A swipe, not a drag, which would first hold the tile and open its more-info view. A slow emulator can turn a
        // swipe into a hold, so each attempt returns to the start view and measures the tile anew. The level moves by as
        // much as the finger does, from where it stands, so the swipe is as long as the change.
        val light = app.pageText("document.querySelector(${quote(SLIDER)}).dataset.entity")!!
        val tile = "[data-module]:not([hidden]) .tile[data-drag=\"light\"][data-entity=\"$light\"]:not([hidden])"
        val from = brightness(light)
        val to = if (from < 0.5) 0.85 else 0.25
        eventually<Boolean>("$light dimmed from ${(from * 100).roundToInt()} to about ${(to * 100).roundToInt()} % in Home Assistant", SWIPES) {
            app.page("(() => { if (location.hash) location.replace('#'); return 0; })()")
            val box = app.bounds(tile)
            val span = ((to - brightness(light)) * box.width()).roundToInt()
            val start = if (span > 0) box.left + box.width() / 8 else box.right - box.width() / 8
            app.device.swipe(start, box.centerY(), start + span, box.centerY(), 40)
            val end = SystemClock.elapsedRealtime() + SWIPE_ANSWER
            var dimmed = false
            while (!dimmed && SystemClock.elapsedRealtime() < end) {
                SystemClock.sleep(250)
                dimmed = abs(brightness(light) - to) <= 0.05
            }
            true.takeIf { dimmed }
        }
    }

    private fun brightness(id: String): Double =
        (ha.entity(id).getValue("attributes").jsonObject["brightness"]?.jsonPrimitive?.doubleOrNull ?: 0.0) / 255

    @Test
    fun d_aScriptReadsAndCallsThroughWindowHaButCannotReachTheToken(): Unit = App().use { app ->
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
        // Left enabled, the probe would toggle the air conditioner on every later page load.
        app.graph.library.setEnabled(probe.id, false)
    }

    @Test
    fun e_anOpenPopupStaysOpenWhileAStateChanges(): Unit = App().use { app ->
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
    fun f1_aModuleBuiltInTheEditorAppearsOnTheDashboard(): Unit = App().use { app ->
        app.openSettings()
        app.find(By.res("open-module")).click()
        app.find(By.res("new-block")).click()
        app.find(By.res("card-own")).click()
        app.find(By.res("block-name")).text = "Flow f"
        app.find(By.res("confirm-name")).click()
        app.find(By.res("code")).text = """<p id="f">{{ $AC }} in the editor</p>"""
        app.find(By.res("save")).click()
        until("saved") { app.graph.library.library.value.blocks.any { it.content.contains("in the editor") } }
        repeat(5) {
            if (!app.shows(DASHBOARD)) {
                app.device.pressBack()
                SystemClock.sleep(600)
            }
        }
        app.find(DASHBOARD)
        until("module f on the dashboard") {
            app.pageText("($READY && document.querySelector('#f')?.textContent) || null") == "${ha.state(AC)} in the editor"
        }
    }

    @Test
    fun f2_theModuleIsStillThereAfterARestart(): Unit = App().use { app ->
        until("module f after the restart") {
            app.pageText("($READY && document.querySelector('#f')?.textContent) || null") == "${ha.state(AC)} in the editor"
        }
    }

    // A start shows the dashboard once and whole: nothing of it before it is drawn, all of it after. From Android 12 the
    // window opens under a cover, which goes once the page is drawn; before that its first frame waits for the page.
    @Test
    fun f3_aColdStartShowsTheDashboardOnceItIsDrawnAndNotBefore(): Unit = FirstFrame().use { first ->
        App().use { app ->
            until("the dashboard") { app.has(TILE) }
            val (frame, after) = first.await()
            val covers = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
            if (covers) until("the cover gone from the drawn dashboard") { !app.covered() }
            SystemClock.sleep(1_000)
            val settled = app.screen()?.let(::ink) ?: 0.0
            assumeTrue("the device copies its screen, and the copy shows the page ($settled)", frame != null && settled > 0.002)
            val shown = ink(frame!!)
            if (covers) {
                assertTrue("the first frame showed $shown of the window, before the dashboard that fills $settled was drawn", shown < settled / 10)
            } else {
                // An emulator can take longer over the dashboard than the start waits for it; that frame is empty by design.
                assumeTrue("the first frame came after $after ms, as late as the start waits", after < MainActivity.FIRST_FRAME_LIMIT - 250)
                assertTrue("the first frame showed $shown of the window, the dashboard fills $settled", shown > settled / 2)
            }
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
                    for (loading in LOADING) assertFalse("$loading on screen", app.shows(loading))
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
        val expected = eventually("Home Assistant again") { listOf(ha.state(DECORATIVE), "${ha.state(AC)} in the editor") }
        assertEquals(expected, shown)
    }

    // With gesture navigation a swipe from a side edge is the system's back: in a view it returns the page to its start
    // and taps nothing on the way. A finger that rests on the edge before it moves, which the system then leaves to the
    // page, starts no long press there; away from the edge a long press still opens the more-info view.
    @Test
    fun h_aSwipeFromTheEdgeGoesBackAndPressesNothing(): Unit = App().use { app ->
        val module = app.graph.library.add(BlockKind.MODULE, "Flow h", EDGE_TILE)
        until("the tile at the edge") { app.has("#h-tile") }
        app.shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.gestural")
        try {
            until("the edges of the back gesture", 30_000) { (app.pageText(EDGE_WIDTH)?.toDoubleOrNull() ?: 0.0) > 0 }
            val width = app.device.displayWidth
            val box = app.bounds("#h-tile")
            val y = box.centerY()

            app.page("(() => { location.replace('#more'); return 0; })()")
            until("the more view") { app.pageText("location.hash") == "#more" }
            // Right after the switch to gesture navigation the system may not yet take a swipe from the edge as its
            // back gesture: the swipe is repeated until it does.
            eventually<Boolean>("the start view after back", SWIPES) {
                app.page(RECORD)
                app.swipe((0..8).map { intArrayOf(width - 2 - it * width / 16, y) }, rest = 0, step = 8)
                val end = SystemClock.elapsedRealtime() + BACK_ANSWER
                var back = false
                while (!back && SystemClock.elapsedRealtime() < end) {
                    SystemClock.sleep(100)
                    back = app.pageText("location.hash") == ""
                }
                true.takeIf { back }
            }
            assertFalse(app.pageText(RECORDED), app.pageText(RECORDED)!!.contains("click"))

            app.page(RECORD)
            app.swipe((0..8).map { intArrayOf(width - 2 - it * width / 16, y) }, rest = 700, step = 16)
            SystemClock.sleep(1_000)
            assertEquals("", app.pageText("location.hash"))
            assertFalse(app.pageText(RECORDED), app.pageText(RECORDED)!!.contains("click"))

            val middle = intArrayOf(box.centerX() - box.width() / 4, y)
            app.swipe(listOf(middle, middle), rest = 800, step = 0)
            until("the more-info view of a long press away from the edge") { app.pageText("location.hash") == "#info" }
        } finally {
            app.page("(() => { location.replace('#'); return 0; })()")
            app.graph.library.setEnabled(module.id, false)
            app.shell("cmd overlay enable-exclusive --category com.android.internal.systemui.navbar.threebutton")
        }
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
        // Among the favorites on the default dashboard's start page.
        const val TILE = "[data-module]:not([hidden]) .tile[data-action=\"switch.toggle\"]:not([hidden])"
        const val SLIDER = "[data-module]:not([hidden]) .tile[data-drag=\"light\"][data-entity]:not([hidden])"
        const val AC = "switch.ac"

        // Timeouts for one swipe to reach Home Assistant and for all attempts together.
        const val SWIPE_ANSWER = 8_000L
        const val SWIPES = 60_000L
        // How long the page may take to go back after a swipe that the system took as its back gesture.
        const val BACK_ANSWER = 3_000L

        const val EXAMPLES = """String(document.documentElement.classList.contains("balm-ready")
            && document.querySelectorAll("section.module").length >= 3
            && document.querySelector('$TILE[data-state]') !== null
            && document.querySelector('$SLIDER') !== null
            && document.querySelector("[popovertarget]") !== null
            && document.querySelector("[popover]") !== null
            && !document.body.innerText.includes("{{"))"""

        const val POPUP_OPEN = "String(document.querySelector('#e-popup').matches(':popover-open'))"


        // A tile that reaches into the right edge, as the last card of a row that scrolls sideways does.
        const val EDGE_TILE = """<div id="h-tile" class="tile" data-entity="$DECORATIVE"
            style="position: fixed; z-index: 20; top: 45%; right: 0; width: 160px; height: 72px">
            <span class="text"><span class="name">Edge</span></span></div>"""

        const val EDGE_WIDTH =
            "String(parseFloat(getComputedStyle(document.documentElement).getPropertyValue('--balm-edge-right')) || 0)"

        // Notes what the page saw of a touch: presses, lifts, cancels and clicks.
        const val RECORD = """(() => {
            window.flowEvents = [];
            if (!window.flowRecording) {
                window.flowRecording = true;
                for (const type of ['pointerdown', 'pointerup', 'pointercancel', 'click']) {
                    addEventListener(type, (event) => window.flowEvents.push(type + '@' + Math.round(event.clientX)), true);
                }
            }
            return 0; })()"""

        const val RECORDED = "window.flowEvents.join(' ')"

        const val SHOWN_VALUES = "$READY ? [document.querySelector('#b')?.textContent ?? null, " +
            "document.querySelector('#f')?.textContent ?? null] : [null, null]"

        val LOADING = listOf(
            By.res("dashboard-empty"),
            By.res("setup"),
            By.res("server-address"),
            By.clazz("android.widget.ProgressBar"),
        )

        // Tries every way a script might reach the login, plus one state read and one action it may do.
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
