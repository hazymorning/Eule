package proto

import androidx.activity.ComponentActivity
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.TouchInjectionScope
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import kotlin.random.Random

private val out = File(System.getProperty("proto.out") ?: "/tmp/zuhause/brightness-and-edit-mode-option-3/proto-out").apply { mkdirs() }

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class GestureProto {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val report = StringBuilder()
    private var failures = 0
    private lateinit var state: ProtoState
    private lateinit var rec: Recorder
    private lateinit var list: LazyListState
    private lateinit var pager: PagerState
    private var slopPx = 0f
    private var dpPx = 1f

    private fun start() {
        state = ProtoState()
        rec = Recorder()
        list = LazyListState()
        pager = PagerState(currentPage = 0) { 3 }
        rule.setContent {
            val density = androidx.compose.ui.platform.LocalDensity.current
            dpPx = density.density
            CardHeightPx = with(density) { (CardHeight + 16.dp).toPx() }
            slopPx = androidx.compose.ui.platform.LocalViewConfiguration.current.touchSlop
            ProtoHome(state, rec, list, pager)
        }
        rule.waitForIdle()
    }

    private fun node(tag: String): SemanticsNodeInteraction = rule.onNodeWithTag(tag, useUnmergedTree = true)

    /** Runs one gesture and records what it turned into. */
    private fun scenario(name: String, expect: (List<String>) -> Boolean, editing: Boolean = false, extra: () -> String = { "" }, gesture: () -> Unit) {
        rule.runOnIdle { state.editing = editing }
        rule.waitForIdle()
        rec.clear()
        val scrollBefore = list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset
        val pageBefore = pager.currentPage + pager.currentPageOffsetFraction
        gesture()
        rule.waitForIdle()
        rule.mainClock.advanceTimeBy(1000)
        rule.waitForIdle()
        val scrolled = (list.firstVisibleItemIndex to list.firstVisibleItemScrollOffset) != scrollBefore
        val paged = (pager.currentPage + pager.currentPageOffsetFraction) != pageBefore
        val events = rec.log.toList() + listOfNotNull(if (scrolled) "page-scrolled" else null, if (paged) "room-row-paged" else null)
        val ok = expect(events)
        if (!ok) failures++
        report.appendLine("%-4s %-62s %s".format(if (ok) "ok" else "FAIL", name, events.joinToString(" | ").ifEmpty { "(nothing)" } + extra()))
    }

    private fun TouchInjectionScope.drag(dx: Float, dy: Float, steps: Int = 10, stepMillis: Long = 16) {
        repeat(steps) { moveBy(Offset(dx * dpPx / steps, dy * dpPx / steps), delayMillis = stepMillis) }
    }

    private fun resetScroll() {
        rule.runOnIdle { kotlinx.coroutines.runBlocking { list.scrollToItem(0); pager.scrollToPage(0) } }
        rule.waitForIdle()
    }

    @Test
    fun gestures() {
        start()
        report.appendLine("touch slop ${slopPx}px = ${slopPx / dpPx}dp; long-press timeout ${android.view.ViewConfiguration.getLongPressTimeout()} ms; density $dpPx")
        report.appendLine("Light card: 120dp high, brightness bar = bottom 48dp. Lock hold control 72dp, 1200 ms. Room row = HorizontalPager inside the vertical LazyColumn.")
        report.appendLine()
        resetScroll()
        val slop = slopPx / dpPx

        scenario("tap on light card body toggles", { it == listOf("toggle light-1 -> off") }) {
            node("light-1").performTouchInput { down(Offset(width / 2f, 20f * dpPx)); advanceEventTime(80); up() }
        }
        scenario("tap on brightness bar toggles too (bar ignores taps)", { it == listOf("toggle light-1 -> on") }) {
            node("light-1-bar").performTouchInput { down(center); advanceEventTime(80); up() }
        }
        scenario("tap with 1.5 slop sideways drift on bar stays a tap (toggles)", { it.size == 1 && it[0].startsWith("toggle light-1") }) {
            node("light-1-bar").performTouchInput { down(center); drag(slop * 1.5f, 0f, steps = 3); up() }
        }
        scenario("2.5 slop sideways slide on bar is a dim, not a toggle", { e -> e.none { it.startsWith("toggle") } && e.any { it.startsWith("brightness-start") } }) {
            node("light-1-bar").performTouchInput { down(center); drag(slop * 2.5f, 0f, steps = 5); up() }
        }
        scenario("tap with 0.75 slop drift on bar (under slop) toggles", { it.size == 1 && it[0].startsWith("toggle light-1") }) {
            node("light-1-bar").performTouchInput { down(center); drag(slop * 0.75f, slop * 0.25f, steps = 3); up() }
        }
        scenario("sideways drag on bar (120dp) sets brightness, throttled", { e ->
            e.first().startsWith("brightness-start") && e.last().startsWith("brightness-end") && e[e.size - 2].substringAfter("=").substringBefore(" ") == e.last().substringAfterLast(" ") && e.none { it.startsWith("toggle") || it.startsWith("edit") } && "page-scrolled" !in e
        }) {
            node("light-1-bar").performTouchInput { down(Offset(width * 0.2f, height / 2f)); drag(120f, 0f, steps = 30, stepMillis = 16); up() }
        }
        scenario("drag on bar at 14 deg sets brightness", { e -> e.any { it.startsWith("brightness-start") } && "page-scrolled" !in e }) {
            node("light-1-bar").performTouchInput { down(Offset(width * 0.3f, height / 2f)); drag(60f, 15f, steps = 15); up() }
        }
        resetScroll()
        scenario("drag on bar at 28 deg scrolls the page (vertical reaches one slop first)", { e -> e.none { it.startsWith("brightness") || it.startsWith("toggle") } && "page-scrolled" in e }) {
            node("light-1-bar").performTouchInput { down(center); drag(slop * 2.4f, -slop * 1.28f, steps = 24); drag(0f, -60f, steps = 10); up() }
        }
        resetScroll()
        scenario("drag on bar at 28 deg in coarse steps: both cross in one event, the bar (child) wins", { e -> e.any { it.startsWith("brightness-start") } }) {
            node("light-1-bar").performTouchInput { down(center); drag(slop * 2.4f, -slop * 1.28f, steps = 8); up() }
        }
        resetScroll()
        scenario("drag on bar at 56 deg scrolls the page", { e -> e.none { it.startsWith("brightness") || it.startsWith("toggle") } && "page-scrolled" in e }) {
            node("light-1-bar").performTouchInput { down(center); drag(-20f, -30f, steps = 10); drag(0f, -60f, steps = 10); up() }
        }
        resetScroll()
        scenario("vertical scroll starting on bar scrolls the page", { e -> e.none { it.startsWith("brightness") || it.startsWith("toggle") } && "page-scrolled" in e }) {
            node("light-1-bar").performTouchInput { down(center); drag(2f, -120f, steps = 12); up() }
        }
        resetScroll()
        scenario("sideways drag on card body: hint only, no brightness, no toggle", { e -> e == listOf("sideways-hint light-1") }) {
            node("light-1").performTouchInput { down(Offset(width * 0.2f, 20f * dpPx)); drag(100f, 0f, steps = 20); up() }
        }
        scenario("still press on bar for the long-press timeout opens edit mode", { e -> e.take(2) == listOf("edit-mode-open from light-1", "lift light-1") && e.none { it.startsWith("toggle") || it.startsWith("brightness") } }) {
            node("light-1-bar").performTouchInput { down(center); advanceEventTime(600); up() }
        }
        scenario("in edit mode: tap selects, does not toggle", { it == listOf("select light-1") }, editing = true) {
            node("light-1").performTouchInput { down(center); advanceEventTime(80); up() }
        }
        scenario("in edit mode: sideways on bar does nothing to brightness", { e -> e.none { it.startsWith("brightness") || it.startsWith("toggle") } }, editing = true) {
            node("light-1-bar").performTouchInput { down(center); drag(80f, 0f); up() }
        }
        rule.runOnIdle { state.editing = false }
        scenario("long press then drag down: edit mode opens and the card moves 2 places, page does not scroll", { e ->
            e.firstOrNull() == "edit-mode-open from light-1" && e.any { it == "move light-1 0->2" } && "page-scrolled" !in e
        }) {
            node("light-1").performTouchInput { down(Offset(width / 2f, 20f * dpPx)); advanceEventTime(600); drag(0f, 272f, steps = 20); up() }
        }
        rule.runOnIdle { state.editing = false; state.cards.add(0, state.cards.removeAt(2)) }
        resetScroll()
        scenario("slow press: 0.6 slop creep over 600 ms still opens edit mode", { e -> e.firstOrNull() == "edit-mode-open from switch-1" }) {
            node("switch-1").performTouchInput { down(center); drag(slop * 0.6f, 0f, steps = 10, stepMillis = 60); up() }
        }
        rule.runOnIdle { state.editing = false }
        scenario("1.5 slop sideways slide on a switch card, then still: no edit mode; release is a tap", { e -> e == listOf("toggle switch-1") }) {
            node("switch-1").performTouchInput { down(center); drag(slop * 1.5f, 0f, steps = 4); advanceEventTime(700); up() }
        }
        scenario("2.5 slop sideways slide on a switch card: neither tap nor edit mode", { e -> e.isEmpty() }) {
            node("switch-1").performTouchInput { down(center); drag(slop * 2.5f, 0f, steps = 6); advanceEventTime(700); up() }
        }

        // Lock
        scenario("tap on lock card body shows the hold hint", { it == listOf("hint lock-1 hold-to-unlock") }) {
            node("lock-1").performTouchInput { down(Offset(40f * dpPx, height / 2f)); advanceEventTime(80); up() }
        }
        scenario("tap on hold control: nothing unlocks", { e -> e == listOf("hold-start lock-1", "hold-released-early lock-1") }) {
            node("lock-1-hold").performTouchInput { down(center); advanceEventTime(80); up() }
        }
        scenario("hold control held 800 ms: no edit mode at 400 ms, no unlock", { e -> e == listOf("hold-start lock-1", "hold-released-early lock-1") && !state.editing }) {
            node("lock-1-hold").performTouchInput { down(center); advanceEventTime(800); up() }
        }
        scenario("hold control held 1300 ms unlocks once", { e -> e == listOf("hold-start lock-1", "unlock lock-1") && !state.editing }) {
            node("lock-1-hold").performTouchInput { down(center); advanceEventTime(1300); up() }
        }
        resetScroll()
        scenario("scroll starting on hold control cancels the hold and scrolls", { e -> e.take(2) == listOf("hold-start lock-1", "hold-cancelled lock-1") && "page-scrolled" in e && "unlock lock-1" !in e }) {
            node("lock-1-hold").performTouchInput { down(center); drag(0f, -150f, steps = 15); advanceEventTime(1500); up() }
        }
        resetScroll()
        scenario("long press on lock card body (outside the control) opens edit mode", { e -> e.firstOrNull() == "edit-mode-open from lock-1" && e.none { it.startsWith("unlock") } }) {
            node("lock-1").performTouchInput { down(Offset(40f * dpPx, height / 2f)); advanceEventTime(600); up() }
        }
        scenario("in edit mode the hold control is inert and a long press on it lifts the card", { e -> e.firstOrNull() == "lift lock-1" && e.none { it.startsWith("hold") || it.startsWith("unlock") } }, editing = true) {
            node("lock-1-hold").performTouchInput { down(center); advanceEventTime(1600); up() }
        }
        rule.runOnIdle { state.editing = false }

        // Room row
        resetScroll()
        scenario("tap on room card opens the room", { it == listOf("open room-0") }) {
            node("room-0").performTouchInput { down(Offset(40f * dpPx, 40f * dpPx)); advanceEventTime(80); up() }
        }
        scenario("tap on room-light switch toggles room light only", { it == listOf("room-light toggle room-0") }) {
            node("room-0-switch").performTouchInput { down(center); advanceEventTime(80); up() }
        }
        scenario("sideways swipe on room card slides the row; no open, no brightness", { e -> e == listOf("room-row-paged") }) {
            node("room-0").performTouchInput { down(Offset(width * 0.8f, 40f * dpPx)); drag(-200f, 0f, steps = 10); up() }
        }
        resetScroll()
        scenario("long press on room-light switch opens edit mode; release does not toggle", { e -> e.firstOrNull() == "edit-mode-open from room-0" && e.none { it.startsWith("room-light") } }) {
            node("room-0-switch").performTouchInput { down(center); advanceEventTime(600); up() }
        }
        rule.runOnIdle { state.editing = false }

        // Accessibility semantics
        val bar = node("light-1-bar").fetchSemanticsNode().config
        val range = bar.getOrNull(SemanticsProperties.ProgressBarRangeInfo)
        val card = node("light-1").fetchSemanticsNode().config
        val hold = node("lock-1-hold").fetchSemanticsNode().config
        report.appendLine()
        report.appendLine("semantics light-1-bar: range=${range?.range} current=${range?.current} steps=${range?.steps} setProgress=${bar.getOrNull(SemanticsActions.SetProgress) != null}")
        report.appendLine("semantics light-1: role=${card.getOrNull(SemanticsProperties.Role)} toggle=${card.getOrNull(SemanticsProperties.ToggleableState)} state='${card.getOrNull(SemanticsProperties.StateDescription)}' longClick='${card.getOrNull(SemanticsActions.OnLongClick)?.label}' actions=${card.getOrNull(SemanticsActions.CustomActions)?.map { it.label }}")
        report.appendLine("semantics lock-1-hold: role=${hold.getOrNull(SemanticsProperties.Role)} longClick='${hold.getOrNull(SemanticsActions.OnLongClick)?.label}' actions=${hold.getOrNull(SemanticsActions.CustomActions)?.map { it.label }}")
        scenario("accessibility: set progress 30 on the bar", { it == listOf("brightness light-1 30 (accessibility)") }) {
            node("light-1-bar").performSemanticsAction(SemanticsActions.SetProgress) { it(30f) }
        }

        report.appendLine()
        report.appendLine("failures: $failures")
        File(out, "gestures.txt").writeText(report.toString())
        println(report)
        check(failures == 0) { "gesture scenarios failed: $failures" }
    }

    @Test
    fun undoRestoresExactly() {
        val r = StringBuilder()
        val history = EditHistory(capacity = 50)
        val k = { verb: String, target: String -> ChangeKey(verb, target) }
        val snapshots = mutableListOf<List<StoredChange>>()
        fun rec(label: String, vararg w: Pair<ChangeKey, String?>) {
            snapshots += history.changes.toList()
            history.record(label, w.map { (key, v) -> key to v?.let { StoredChange(key, it) } })
            r.appendLine("%-34s -> %s".format(label, history.changes.joinToString { "${it.key.verb}:${it.key.target}=${it.value}" }))
        }
        rec("hide kitchen/light-1", k("hide", "kitchen/light-1") to "true")
        rec("resize kitchen/switch-1 wide", k("resize", "kitchen/switch-1") to "wide")
        rec("rename hall/lock-1", k("rename", "hall/lock-1") to "Front door")
        rec("move kitchen/light-2 after switch-1", k("move", "kitchen/light-2") to "after:switch-1")
        rec("resize kitchen/switch-1 large", k("resize", "kitchen/switch-1") to "large")
        rec("resize kitchen/switch-1 back to automatic", k("resize", "kitchen/switch-1") to null)
        snapshots += history.changes.toList(); history.resetRoom("kitchen")
        r.appendLine("%-34s -> %s".format("reset kitchen", history.changes.joinToString { "${it.key.verb}:${it.key.target}=${it.value}" }))
        snapshots += history.changes.toList(); history.resetAll()
        r.appendLine("%-34s -> %s".format("reset everything", history.changes.joinToString { "${it.key.verb}:${it.key.target}=${it.value}" }))
        var ok = true
        while (history.steps.isNotEmpty()) {
            val step = history.undo()!!
            val expected = snapshots.removeAt(snapshots.lastIndex)
            val same = history.changes == expected
            ok = ok && same
            r.appendLine("undo %-29s -> %s %s".format(step.label, history.changes.joinToString { "${it.key.verb}:${it.key.target}=${it.value}" }, if (same) "(= before)" else "(MISMATCH)"))
        }
        // Random sequences: every undo must give back exactly the store before that step.
        val random = Random(7)
        var trials = 0
        var mismatches = 0
        repeat(2000) {
            val h = EditHistory(capacity = 50)
            val snaps = mutableListOf<List<StoredChange>>()
            repeat(random.nextInt(1, 40)) {
                snaps += h.changes.toList()
                val recorded = when (random.nextInt(10)) {
                    0 -> h.resetRoom("room${random.nextInt(3)}")
                    else -> {
                        val writes = List(random.nextInt(1, 3)) {
                            val key = ChangeKey(listOf("hide", "resize", "move", "rename")[random.nextInt(4)], "room${random.nextInt(3)}/card${random.nextInt(6)}")
                            key to (if (random.nextInt(5) == 0) null else StoredChange(key, "v${random.nextInt(100)}"))
                        }.distinctBy { it.first }
                        h.record("edit", writes)
                    }
                }
                if (!recorded) snaps.removeAt(snaps.lastIndex)
                if (snaps.size > h.steps.size) snaps.subList(0, snaps.size - h.steps.size).clear()
            }
            while (h.steps.isNotEmpty()) {
                h.undo(); trials++
                if (h.changes != snaps.removeAt(snaps.lastIndex)) mismatches++
            }
        }
        r.appendLine()
        r.appendLine("random sequences: $trials undos, $mismatches mismatches")
        File(out, "undo.txt").writeText(r.toString())
        println(r)
        check(ok && mismatches == 0)
    }
}
