package io.github.hazymorning.zuhause.proto

import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class GestureArbitrationTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var state: ProtoState
    private val out = mutableListOf<String>()

    private fun start(configure: ProtoState.() -> Unit = {}) {
        compose.mainClock.autoAdvance = false
        val log = EventLog { compose.mainClock.currentTime }
        state = ProtoState(log).apply(configure)
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides RecordingHaptics(log)) { ProtoHome(state) }
        }
        frames(3)
        out += "# density=${compose.density.density} touchSlop(px)=${compose.activity.let { android.view.ViewConfiguration.get(it).scaledTouchSlop }} " +
            "longPressTimeout(ms)=${android.view.ViewConfiguration.getLongPressTimeout()}"
    }

    private val lp: Long get() = android.view.ViewConfiguration.getLongPressTimeout().toLong()

    private fun frames(n: Int) = repeat(n) { compose.mainClock.advanceTimeByFrame() }
    private fun pause(ms: Long) { compose.mainClock.advanceTimeBy(ms); frames(1) }
    private fun node(tag: String): SemanticsNodeInteraction = compose.onNodeWithTag(tag, useUnmergedTree = true)

    private fun note(text: String) { out += "t=${compose.mainClock.currentTime} >> $text" }

    private fun drag(tag: String, total: Offset, steps: Int = 20, stepMillis: Long = 16, holdFirst: Long = 0, release: Boolean = true, at: Offset? = null) {
        node(tag).performTouchInput { down(at ?: center) }
        if (holdFirst > 0) pause(holdFirst)
        repeat(steps) {
            node(tag).performTouchInput { moveBy(Offset(total.x / steps, total.y / steps)) }
            compose.mainClock.advanceTimeBy(stepMillis)
        }
        if (release) node(tag).performTouchInput { up() }
        frames(2)
    }

    private fun press(tag: String, millis: Long, at: ((Offset, Offset) -> Offset)? = null) {
        node(tag).performTouchInput { down(at?.invoke(center, Offset(width.toFloat(), height.toFloat())) ?: center) }
        pause(millis)
        node(tag).performTouchInput { up() }
        frames(2)
    }

    private fun summary(): String = "editing=${state.editing} selected=${state.selected} lightOn=${state.lightOn} " +
        "level=${(state.shownLevel() * 100).roundToInt()}% scroll=${state.scroll.value} page=${state.pager.currentPage} " +
        "unlocks=${state.lockCompleted} hint=${state.hint} openedRoom=${state.openedRoom}"

    private fun finish(name: String) {
        frames(30)
        out += "# end: ${summary()}"
        val dir = File(System.getProperty("log.dir") ?: "logs").apply { mkdirs() }
        File(dir, "$name.log").writeText((out + "# event log" + state.log.lines).joinToString("\n") + "\n")
        println("== $name: ${summary()}")
    }

    @Test fun tap() {
        start()
        node("light").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(60)
        node("light").performTouchInput { up() }
        note("after up, before any frame: lightOn=${state.lightOn}")
        val drawsBefore = state.draws
        frames(1)
        note("one frame later: lightOn=${state.lightOn}, card redrawn=${state.draws > drawsBefore}")
        finish("tap")
    }

    @Test fun shortPress() {
        start()
        press("light", 300)
        finish("press-300ms")
    }

    @Test fun brightnessDragFromOn() {
        start { lightOn = true; lightLevel = 0.6f }
        val cardRecBefore = state.cardRecompositions
        val labelRecBefore = state.labelRecompositions
        val width = node("light").fetchSemanticsNode().size.width.toFloat()
        drag("light", Offset(width * 0.25f, 0f), steps = 20, stepMillis = 16)
        note("card recompositions during drag=${state.cardRecompositions - cardRecBefore}, label recompositions=${state.labelRecompositions - labelRecBefore}, draws=${state.draws}")
        pause(600)
        note("commands sent=${state.log.count("command start")}, frequent ticks=${state.log.count("haptic SegmentFrequentTick")}, edge ticks=${state.log.count("haptic SegmentTick")}")
        finish("drag-from-on")
    }

    @Test fun brightnessDragFromOff() {
        start { lightOn = false; lightLevel = 0.6f }
        val width = node("light").fetchSemanticsNode().size.width.toFloat()
        drag("light", Offset(width * 0.30f + 24f, 0f))
        pause(600)
        finish("drag-from-off")
    }

    @Test fun brightnessDragToOff() {
        start { lightOn = true; lightLevel = 0.6f }
        val width = node("light").fetchSemanticsNode().size.width.toFloat()
        drag("light", Offset(-width * 0.9f, 0f))
        pause(600)
        finish("drag-to-off")
    }

    @Test fun verticalDragOnLightScrolls() {
        start { lightOn = true }
        drag("light", Offset(0f, -400f))
        finish("vertical-on-light")
    }

    @Test fun angleSweep() {
        start { lightOn = true; lightLevel = 0.5f }
        for (deg in listOf(10, 30, 40, 44, 46, 50, 60, 80)) {
            val r = 160f
            val rad = Math.toRadians(deg.toDouble())
            val before = state.log.count("brightness drag start")
            drag("light", Offset((r * cos(rad)).toFloat(), -(r * sin(rad)).toFloat()), steps = 16)
            val brightness = state.log.count("brightness drag start") > before
            note("angle from horizontal=$deg deg: winner=${if (brightness) "brightness" else if (state.scroll.value != 0) "page scroll" else "none"} (scroll=${state.scroll.value}, level=${(state.shownLevel() * 100).roundToInt()}%)")
            compose.runOnIdle { state.scroll.dispatchRawDelta(-state.scroll.value.toFloat()); state.lightOn = true; state.lightLevel = 0.5f }
            frames(30)
        }
        finish("angle-sweep")
    }

    @Test fun longPressOpensEditWithoutToggle() {
        start()
        press("light", lp + 50)
        finish("long-press-light")
    }

    @Test fun longPressThenMove() {
        start()
        node("light").performTouchInput { down(center) }
        pause(lp + 50)
        note("after long-press timeout + 50 ms: editing=${state.editing} picked=${state.picked}")
        repeat(10) {
            node("light").performTouchInput { moveBy(Offset(20f, 15f)) }
            compose.mainClock.advanceTimeBy(16)
        }
        frames(1)
        note("while held: pickedOffset=${state.pickedOffset}")
        node("light").performTouchInput { up() }
        finish("long-press-then-move")
    }

    @Test fun longPressOnPage() {
        start()
        press("filler", lp + 50) { c, s -> Offset(c.x, 150f) }
        finish("long-press-page")
    }

    @Test fun longPressOnStatusLine() {
        start()
        press("status", lp + 50)
        finish("long-press-status")
    }

    @Test fun roomRow() {
        start()
        node("room-0").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(-60f, 0f), delayMillis = 16) }
            up()
        }
        pause(1500)
        note("after a 600 px sideways swipe on a room card (page 900 px): page=${state.pager.currentPage}, editing=${state.editing}, brightness drags=${state.log.count("brightness drag start")}")
        press("room-1", 60)
        note("after tap on room card: openedRoom=${state.openedRoom}")
        press("room-light-1", 60)
        press("room-1", lp + 50)
        finish("room-row")
    }

    @Test fun lock() {
        start()
        press("lock", 60)
        note("tap: unlocks=${state.lockCompleted} hint=${state.hint}")
        state.hint = null
        press("lock", 600)
        note("hold 600 ms then release: unlocks=${state.lockCompleted} editing=${state.editing} hint=${state.hint}")
        state.hint = null
        node("lock").performTouchInput { down(center) }
        pause(lp + 50)
        note("held long-press timeout + 50 ms: editing=${state.editing} (long press elsewhere would open edit mode here)")
        pause(1500 - lp)
        note("held 1550 ms: unlocks=${state.lockCompleted}")
        node("lock").performTouchInput { up() }
        frames(2)
        note("released after completion: hint=${state.hint}")
        drag("lock", Offset(0f, -300f))
        note("vertical drag from lock: scroll=${state.scroll.value} unlocks=${state.lockCompleted}")
        finish("lock")
    }

    @Test fun flingThenTap() {
        start()
        node("filler").performTouchInput {
            down(Offset(center.x, 300f))
            repeat(4) { moveBy(Offset(0f, -40f), delayMillis = 16) }
            up()
        }
        frames(2)
        val top = node("light").fetchSemanticsNode().boundsInRoot.top
        note("fling running: scroll=${state.scroll.value} inProgress=${state.scroll.isScrollInProgress} light card top=${top.roundToInt()} px")
        node("light").performTouchInput { down(Offset(center.x, height - 20f)); up() }
        frames(2)
        note("tap on the light card during the fling: lightOn=${state.lightOn} inProgress=${state.scroll.isScrollInProgress}")
        pause(3000)
        node("light").performTouchInput { down(Offset(center.x, height - 20f)); up() }
        frames(2)
        note("tap after the fling settled: lightOn=${state.lightOn}")
        finish("fling-then-tap")
    }

    @Test fun tapWhileRoomRowSettles() {
        start()
        node("room-0").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(-60f, 0f), delayMillis = 16) }
            up()
        }
        frames(2)
        note("room row settling: inProgress=${state.pager.isScrollInProgress} page=${state.pager.currentPage}")
        node("room-1").performTouchInput { down(center); up() }
        frames(2)
        note("tap on room card while the row settles: openedRoom=${state.openedRoom}")
        pause(2000)
        node("room-1").performTouchInput { down(center); up() }
        frames(2)
        note("tap after settle: openedRoom=${state.openedRoom} page=${state.pager.currentPage}")
        finish("tap-while-row-settles")
    }

    @Test fun editMode() {
        start { lightOn = true; lightLevel = 0.5f }
        press("filler", lp + 50) { c, _ -> Offset(c.x, 150f) }
        note("edit mode entered from page: editing=${state.editing}")
        press("light", 60)
        note("tap in edit mode: selected=${state.selected} lightOn=${state.lightOn}")
        val width = node("light").fetchSemanticsNode().size.width.toFloat()
        drag("light", Offset(width * 0.3f, 0f))
        note("horizontal drag in edit mode: level=${(state.shownLevel() * 100).roundToInt()}% scroll=${state.scroll.value}")
        drag("light", Offset(0f, -200f))
        note("vertical drag on card in edit mode: scroll=${state.scroll.value}")
        pause(3000)
        compose.runOnIdle { state.scroll.dispatchRawDelta(-state.scroll.value.toFloat()) }
        frames(5)
        val g = node("light-grip").fetchSemanticsNode().boundsInRoot
        note("grip bounds=$g")
        drag("light-grip", Offset(120f, 40f), steps = 10)
        note("grip drag: see log")
        node("lock").performTouchInput { down(center) }
        pause(1600)
        note("hold lock 1600 ms in edit mode: unlocks=${state.lockCompleted} picked=${state.picked}")
        node("lock").performTouchInput { up() }
        finish("edit-mode")
    }

    @Test fun slowInBoundsMoveOnSwitch() {
        start()
        node("switch").performTouchInput { down(Offset(40f, center.y)) }
        repeat(10) {
            node("switch").performTouchInput { moveBy(Offset(9f, 0f)) }
            compose.mainClock.advanceTimeBy(30)
        }
        pause(200)
        note("moved 90 px sideways within the card, no horizontal consumer: editing=${state.editing} picked=${state.picked}")
        node("switch").performTouchInput { up() }
        finish("slow-move-switch")
    }

    @Test fun accessibility() {
        start { lightOn = true; lightLevel = 0.6f }
        val config = node("light").fetchSemanticsNode().config
        note("stateDescription=${config.getOrNull(SemanticsProperties.StateDescription)}")
        note("progressBarRangeInfo=${config.getOrNull(SemanticsProperties.ProgressBarRangeInfo)}")
        note("onClick=${config.getOrNull(SemanticsActions.OnClick) != null} onLongClick label=${config.getOrNull(SemanticsActions.OnLongClick)?.label}")
        note("customActions=${config.getOrNull(SemanticsActions.CustomActions)?.map { it.label }}")
        compose.runOnIdle { config.getOrNull(SemanticsActions.SetProgress)?.action?.invoke(70f) }
        pause(300)
        note("after SetProgress(70): level=${(state.shownLevel() * 100).roundToInt()}% commands=${state.log.count("command start")}")
        val lock = node("lock").fetchSemanticsNode().config
        note("lock customActions=${lock.getOrNull(SemanticsActions.CustomActions)?.map { it.label }} onLongClick=${lock.getOrNull(SemanticsActions.OnLongClick)?.label}")
        finish("accessibility")
    }
}
