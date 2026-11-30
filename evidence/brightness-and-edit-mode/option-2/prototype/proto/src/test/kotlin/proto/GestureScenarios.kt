package proto

import android.view.View
import android.view.ViewGroup
import android.view.accessibility.AccessibilityNodeInfo
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.lerp
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.math.cos
import kotlin.math.sin

/**
 * Scripted gestures against the probe screen. Every event is its own frame (16 ms), and the main
 * clock is advanced by hand, so timeouts (long press 400 ms, lock hold 1000 ms) run as on a phone.
 * Each scenario writes what happened to logs/<scenario>.log before it checks the outcome.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h640dp-xhdpi")
class GestureScenarios {
    @get:Rule
    val compose = createEmptyComposeRule()

    private lateinit var probe: Probe
    private lateinit var activity: ComponentActivity
    private var controller: org.robolectric.android.controller.ActivityController<ComponentActivity>? = null
    private var start = 0L

    private fun show(variant: Variant = Variant.Proposed, showSwitches: Boolean = false) {
        controller?.pause()?.stop()?.destroy()
        probe = Probe(variant, showSwitches)
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        activity = controller!!.get()
        activity.setContent { ProbeScreen(probe) }
        compose.mainClock.autoAdvance = false
        compose.waitForIdle()
        frame()
        start = compose.mainClock.currentTime
        probe.clock = { compose.mainClock.currentTime - start }
        val root = compose.onRoot().fetchSemanticsNode().size
        probe.record("  root ${root.width}x${root.height} px, density ${compose.density.density}, touch slop ${android.view.ViewConfiguration.get(activity).scaledTouchSlop} px")
    }

    private fun px(dp: Float) = with(compose.density) { dp.dp.toPx() }

    private fun centre(tag: String): Offset = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot.center

    private fun frame(ms: Long = 16) {
        compose.mainClock.advanceTimeBy(ms)
    }

    private fun press(at: Offset) {
        probe.record("  down at (%.0f, %.0f)".format(at.x, at.y))
        compose.onRoot().performTouchInput { down(at) }
        frame()
    }

    private fun moveTo(at: Offset) {
        compose.onRoot().performTouchInput { moveTo(at) }
        frame()
    }

    private fun release() {
        probe.record("  up")
        compose.onRoot().performTouchInput { up() }
        frame()
    }

    private fun waitMs(ms: Long) {
        var t = 0L
        while (t < ms) {
            frame()
            t += 16
        }
    }

    private fun stroke(from: Offset, to: Offset, durationMs: Long) {
        val steps = (durationMs / 16).toInt().coerceAtLeast(1)
        for (i in 1..steps) moveTo(lerp(from, to, i / steps.toFloat()))
    }

    private fun gesture(from: Offset, to: Offset, durationMs: Long, holdFirstMs: Long = 0) {
        press(from)
        if (holdFirstMs > 0) waitMs(holdFirstMs)
        stroke(from, to, durationMs)
        release()
        waitMs(200)
    }

    private fun summary(): String =
        "page scrolled ${probe.page.value} px; room row at item ${probe.roomRow.firstVisibleItemIndex} " +
            "+${probe.roomRow.firstVisibleItemScrollOffset} px; editing=${probe.isEditing}; counts=${probe.counts.toSortedMap()}"

    private fun log(name: String, vararg extra: String) {
        val directory = File(System.getProperty("proto.logs") ?: "build/logs").apply { mkdirs() }
        val text = buildString {
            appendLine("scenario: $name (variant ${probe.variant})")
            probe.lines.forEach { appendLine(it) }
            appendLine("summary: ${summary()}")
            extra.forEach { appendLine(it) }
        }
        File(directory, "$name.log").writeText(text)
    }

    @Test
    fun tap() {
        show()
        press(centre("light-desk"))
        waitMs(80)
        release()
        log("tap")
        assertEquals(1, probe.count("toggle:desk"))
        assertEquals(0, probe.page.value)
        assertTrue(!probe.isEditing)
    }

    @Test
    fun longPressLight() {
        show()
        press(centre("light-desk"))
        waitMs(500)
        release()
        log("long-press-light")
        assertEquals(1, probe.count("edit:card:desk"))
        assertEquals(0, probe.count("toggle:desk"))
        assertEquals(1, probe.count("haptic:LongPress"))
    }

    @Test
    fun slideRightThenLeft() {
        show()
        val c = centre("light-desk")
        gesture(c, c + Offset(px(64f), 0f), 320)
        val afterRight = probe.percent("desk")
        gesture(c, c - Offset(px(140f), 0f), 320)
        val afterLeft = probe.percent("desk")
        log("slide", "after right +64 dp: $afterRight %", "after left -140 dp: $afterLeft %")
        assertTrue(afterRight >= 75)
        assertTrue(afterLeft <= 5)
        assertEquals(0, probe.count("toggle:desk"))
        assertTrue(!probe.isEditing)
        assertEquals(0, probe.page.value)
    }

    @Test
    fun verticalSwipeOnLight() {
        show()
        val c = centre("light-r0a")
        gesture(c, c - Offset(0f, px(300f)), 400)
        log("vertical-swipe-on-light")
        assertTrue(probe.page.value > px(200f))
        assertEquals(50, probe.percent("r0a"))
        assertEquals(0, probe.count("toggle:r0a"))
        assertTrue(!probe.isEditing)
    }

    @Test
    fun verticalSwipeOnLightSeedVariant() {
        show(Variant.SeedVertical)
        val c = centre("light-r0a")
        gesture(c, c - Offset(0f, px(300f)), 400)
        log("seed-vertical-swipe-on-light")
        assertEquals(0, probe.page.value)
    }

    @Test
    fun angleSweep() {
        val rows = mutableListOf("angle from horizontal | proposed (horizontal brightness) | seed (vertical brightness)")
        for (angle in 0..90 step 5) {
            val outcome = Variant.entries.filter { it != Variant.ClickableFirst }.map { variant ->
                show(variant)
                val c = centre("light-r0a")
                val r = Math.toRadians(angle.toDouble())
                val end = c + Offset((px(60f) * cos(r)).toFloat(), -(px(60f) * sin(r)).toFloat())
                gesture(c, end, 240)
                when {
                    probe.percent("r0a") != 50 -> "brightness ${probe.percent("r0a")} %"
                    probe.page.value > 0 -> "page scroll ${probe.page.value} px"
                    else -> "nothing (${probe.counts.keys.filter { !it.startsWith(" ") }})"
                }
            }
            rows += "%3d deg | %s | %s".format(angle, outcome[0], outcome[1])
        }
        val directory = File(System.getProperty("proto.logs") ?: "build/logs").apply { mkdirs() }
        File(directory, "angle-sweep.log").writeText(
            "60 dp strokes over 240 ms from the centre of a light card, up and to the right\n" +
                rows.joinToString("\n") + "\n",
        )
    }

    @Test
    fun pressThenSlide() {
        for (variant in listOf(Variant.Proposed, Variant.ClickableFirst)) {
            for (holdFirst in listOf(300L, 500L)) {
                show(variant)
                val c = centre("light-desk")
                gesture(c, c + Offset(px(64f), 0f), 320, holdFirstMs = holdFirst)
                val name = "press-${holdFirst}ms-then-slide-${variant.name.lowercase()}"
                log(name, "brightness after: ${probe.percent("desk")} %")
                if (holdFirst == 300L) {
                    assertTrue(probe.percent("desk") >= 75)
                    assertTrue(!probe.isEditing)
                } else {
                    assertTrue(probe.isEditing)
                    if (variant == Variant.Proposed) assertEquals(50, probe.percent("desk"))
                }
            }
        }
    }

    @Test
    fun lock() {
        val results = mutableListOf<String>()
        for ((label, holdMs) in listOf("tap" to 80L, "hold-600ms" to 600L, "hold-1100ms" to 1100L)) {
            show()
            press(centre("lock-door"))
            waitMs(holdMs)
            release()
            waitMs(200)
            log("lock-$label")
            results += "$label: operate=${probe.count("lockOperate:door")} hint=${probe.count("lockHint:door")} editing=${probe.isEditing}"
        }
        show()
        val c = centre("lock-door")
        gesture(c, c - Offset(0f, px(200f)), 300)
        log("lock-then-scroll")
        results += "press then vertical drag: operate=${probe.count("lockOperate:door")} page=${probe.page.value}"
        File(System.getProperty("proto.logs") ?: "build/logs", "lock.log").writeText(results.joinToString("\n") + "\n")
        assertTrue(results[0].startsWith("tap: operate=0 hint=1 editing=false"))
        assertTrue(results[1].startsWith("hold-600ms: operate=0 hint=1 editing=false"))
        assertTrue(results[2].startsWith("hold-1100ms: operate=1 hint=0 editing=false"))
    }

    @Test
    fun sidewaysSwipeOnSwitch() {
        show(showSwitches = true)
        for (name in listOf("plain", "guarded")) {
            val c = centre("switch-$name")
            gesture(c, c + Offset(px(48f), 0f), 240)
        }
        log("sideways-swipe-on-switch")
        assertEquals(1, probe.count("toggle:plain"))
        assertEquals(0, probe.count("toggle:guarded"))
        assertEquals(0, probe.page.value)
    }

    @Test
    fun backgroundLongPress() {
        show()
        press(centre("header"))
        waitMs(500)
        release()
        log("long-press-header")
        assertEquals(1, probe.count("edit:background"))
        assertEquals(1, probe.count("haptic:LongPress"))
    }

    @Test
    fun roomRow() {
        show()
        val c = centre("room-0")
        gesture(c, c - Offset(px(200f), 0f), 300)
        log("room-row-swipe")
        assertTrue(probe.roomRow.firstVisibleItemScrollOffset > 0 || probe.roomRow.firstVisibleItemIndex > 0)
        assertEquals(0, probe.count("open:room0"))

        show()
        press(centre("room-0")); waitMs(80); release()
        press(centre("roomLight-0")); waitMs(80); release()
        log("room-row-taps")
        assertEquals(1, probe.count("open:room0"))
        assertEquals(1, probe.count("roomLight:room0"))

        show()
        press(centre("roomLight-0")); waitMs(500); release()
        log("room-light-long-press")
        assertEquals(1, probe.count("edit:roomLight:0"))
        assertEquals(0, probe.count("roomLight:room0"))
        assertEquals(0, probe.count("open:room0"))

        show()
        val s = centre("roomLight-0")
        gesture(s, s - Offset(px(200f), 0f), 300)
        log("room-row-swipe-from-switch")
        assertEquals(0, probe.count("roomLight:room0"))
    }

    @Test
    fun flingThenTap() {
        show()
        val c = centre("light-r0a")
        press(c)
        stroke(c, c - Offset(0f, px(160f)), 48)
        release()
        val afterRelease = probe.page.value
        frame(); frame()
        probe.record("  scrolling: ${probe.page.isScrollInProgress}")
        val spot = Offset(px(100f), px(420f))
        val before = probe.counts.keys.filter { !it.startsWith(" ") }.toSet()
        press(spot); waitMs(32); release()
        val caught = probe.counts.keys.filter { !it.startsWith(" ") } - before
        waitMs(4000)
        val settled = probe.page.value
        probe.record("  settled, scrolling: ${probe.page.isScrollInProgress}")
        press(spot); waitMs(32); release()
        val afterSettle = probe.counts.keys.filter { !it.startsWith(" ") } - before - caught.toSet()
        log(
            "fling-then-tap",
            "page at release $afterRelease px, settled at $settled px",
            "events from the tap during the fling: $caught",
            "events from the same tap after the page settled: $afterSettle",
        )
        assertTrue(caught.isEmpty())
        assertTrue(afterSettle.isNotEmpty())
    }

    @Test
    fun editModeTapsSelect() {
        show()
        press(centre("header")); waitMs(500); release()
        press(centre("light-desk")); waitMs(80); release()
        val c = centre("light-desk")
        gesture(c, c + Offset(px(64f), 0f), 320)
        press(centre("lock-door")); waitMs(1100); release()
        log("edit-mode")
        assertEquals(0, probe.count("toggle:desk"))
        assertEquals(1, probe.count("select:desk"))
        assertEquals(50, probe.percent("desk"))
        assertEquals(0, probe.count("lockOperate:door"))
    }

    @Test
    fun accessibility() {
        show()
        val lightNode = compose.onNodeWithTag("light-desk").fetchSemanticsNode()
        val lockNode = compose.onNodeWithTag("lock-door").fetchSemanticsNode()
        val lines = mutableListOf<String>()
        fun describe(tag: String, node: androidx.compose.ui.semantics.SemanticsNode) {
            val c = node.config
            lines += "$tag semantics: contentDescription=${c.getOrNull(SemanticsProperties.ContentDescription)}, " +
                "stateDescription=${c.getOrNull(SemanticsProperties.StateDescription)}, " +
                "onClick label=${c.getOrNull(SemanticsActions.OnClick)?.label}, " +
                "onLongClick label=${c.getOrNull(SemanticsActions.OnLongClick)?.label}, " +
                "range=${c.getOrNull(SemanticsProperties.ProgressBarRangeInfo)}, " +
                "setProgress=${c.getOrNull(SemanticsActions.SetProgress)?.label}, " +
                "customActions=${c.getOrNull(SemanticsActions.CustomActions)?.map { it.label }}"
        }
        describe("light-desk", lightNode)
        describe("lock-door", lockNode)

        val composeView = findComposeView(activity.window.decorView)
        val provider = composeView?.accessibilityNodeProvider
        if (provider != null) {
            val info = provider.createAccessibilityNodeInfo(lightNode.id)
            if (info != null) {
                lines += "light-desk AccessibilityNodeInfo: className=${info.className}, " +
                    "rangeInfo=${info.rangeInfo?.let { "${it.min}..${it.max} current ${it.current}" }}, " +
                    "actions=${info.actionList.map { a -> "${actionName(a.id)}${a.label?.let { "('$it')" } ?: ""}" }}"
                val forward = provider.performAction(lightNode.id, AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, null)
                compose.waitForIdle(); frame()
                lines += "ACTION_SCROLL_FORWARD performed=$forward -> brightness ${probe.percent("desk")} %"
                val click = provider.performAction(lightNode.id, AccessibilityNodeInfo.ACTION_CLICK, null)
                compose.waitForIdle(); frame()
                lines += "ACTION_CLICK performed=$click -> toggles ${probe.count("toggle:desk")}"
            } else {
                lines += "no AccessibilityNodeInfo for the light card (accessibility not enabled in this sandbox)"
            }
            val lockInfo = provider.createAccessibilityNodeInfo(lockNode.id)
            if (lockInfo != null) {
                lines += "lock-door AccessibilityNodeInfo actions=${lockInfo.actionList.map { a -> "${actionName(a.id)}${a.label?.let { "('$it')" } ?: ""}" }}"
                val long = provider.performAction(lockNode.id, AccessibilityNodeInfo.ACTION_LONG_CLICK, null)
                compose.waitForIdle(); frame()
                lines += "ACTION_LONG_CLICK performed=$long -> lock operated ${probe.count("lockOperate:door")}"
            }
        } else {
            lines += "no accessibility node provider"
        }
        File(System.getProperty("proto.logs") ?: "build/logs", "accessibility.log").writeText(lines.joinToString("\n") + "\n")
    }

    private fun findComposeView(view: View): View? {
        if (view.javaClass.name.endsWith("AndroidComposeView")) return view
        if (view is ViewGroup) for (i in 0 until view.childCount) findComposeView(view.getChildAt(i))?.let { return it }
        return null
    }

    private fun actionName(id: Int): String = when (id) {
        AccessibilityNodeInfo.ACTION_CLICK -> "CLICK"
        AccessibilityNodeInfo.ACTION_LONG_CLICK -> "LONG_CLICK"
        AccessibilityNodeInfo.ACTION_SCROLL_FORWARD -> "SCROLL_FORWARD"
        AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD -> "SCROLL_BACKWARD"
        AccessibilityNodeInfo.ACTION_ACCESSIBILITY_FOCUS -> "ACCESSIBILITY_FOCUS"
        AccessibilityNodeInfo.ACTION_CLEAR_ACCESSIBILITY_FOCUS -> "CLEAR_ACCESSIBILITY_FOCUS"
        AccessibilityNodeInfo.ACTION_FOCUS -> "FOCUS"
        android.R.id.accessibilityActionSetProgress -> "SET_PROGRESS"
        android.R.id.accessibilityActionShowOnScreen -> "SHOW_ON_SCREEN"
        else -> "custom#$id"
    }
}
