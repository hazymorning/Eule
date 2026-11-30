package proto

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

private val out = File(System.getProperty("proto.out") ?: "/tmp/zuhause/room-transition-3/proto-out").apply { mkdirs() }

abstract class ProtoBase {
    abstract val rule: androidx.compose.ui.test.junit4.AndroidComposeTestRule<*, ComponentActivity>
    val backStack = mutableStateListOf<Any>(HomeKey)
    val log = StringBuilder()
    var frame = 0
    var last = Counters.snapshot()

    fun start() {
        rule.setContent { ProtoApp(backStack) }
        rule.waitForIdle()
        rule.mainClock.autoAdvance = false
    }

    fun step(label: String = "", capture: String? = null) {
        rule.mainClock.advanceTimeByFrame()
        rule.waitForIdle()
        record(label)
        if (capture != null) capture(capture)
    }

    fun record(label: String) {
        val now = Counters.snapshot()
        val d = now.zip(last) { a, b -> a - b }
        last = now
        val t = lastTransitions
        val p = rooms.joinToString(" ") { "%s=%.3f".format(it.id.take(3), t.progressOf(it.id)) }
        log.appendLine(
            "%3d %-28s %s | dHomeComp %d dRoomComp %d dRoomCardComp %d dHomeMeasure %d dRoomMeasure %d windowLayer %d dRoomFresh %d | stack %s"
                .format(frame++, label, p, d[0], d[1], d[2], d[3], d[4], d[5], d[6], backStack.joinToString(",") { it.toString() }),
        )
    }

    fun capture(name: String) {
        val bitmap = rule.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    fun back(started: Boolean = false, progress: Float? = null, cancel: Boolean = false, complete: Boolean = false) {
        rule.runOnUiThread {
            val dispatcher = rule.activity.onBackPressedDispatcher
            when {
                started -> dispatcher.dispatchOnBackStarted(BackEventCompat(4f, 1200f, 0f, BackEventCompat.EDGE_LEFT))
                progress != null -> dispatcher.dispatchOnBackProgressed(
                    BackEventCompat(4f + progress * 1000f, 1200f, progress, BackEventCompat.EDGE_LEFT),
                )
                cancel -> dispatcher.dispatchOnBackCancelled()
                complete -> dispatcher.onBackPressed()
            }
        }
    }

    fun write(name: String) = File(out, "$name.txt").writeText(log.toString())
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-xxhdpi")
class RoomTransitionProto : ProtoBase() {
    @get:Rule
    override val rule = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun openGestureCommitCancelReopenSwitch() {
        start()
        capture("a00-home")
        record("idle home")
        // Open the kitchen from its card.
        rule.onNodeWithTag("card-kitchen").performClick()
        record("tap kitchen")
        for (f in 0..34) step("open", capture = if (f in setOf(0, 1, 2, 3, 4, 6, 9, 14)) "a%02d-open-f%02d".format(f + 1, f) else null)
        capture("a30-open-settled")

        // Predictive back gesture, finger moving across, then released (commit).
        log.appendLine("--- back gesture")
        back(started = true); step("gesture start")
        for (g in listOf(0.05f, 0.1f, 0.2f, 0.3f, 0.4f, 0.5f)) {
            back(progress = g)
            step("gesture %.2f".format(g), capture = if (g == 0.2f || g == 0.5f) "b-gesture-%02d".format((g * 100).toInt()) else null)
        }
        back(complete = true); step("release (commit)")
        for (f in 0..30) step("closing", capture = if (f == 6) "b-closing-f06" else null)
        capture("b-closed")

        // Open again, then cancel a gesture.
        log.appendLine("--- cancel")
        rule.onNodeWithTag("card-kitchen").performClick()
        repeat(35) { step("open") }
        back(started = true); step("gesture start")
        for (g in listOf(0.1f, 0.2f, 0.3f)) { back(progress = g); step("gesture %.2f".format(g)) }
        for (g in listOf(0.2f, 0.1f, 0.0f)) { back(progress = g); step("system returns %.2f".format(g)) }
        back(cancel = true); step("cancelled")
        repeat(25) { step("settle") }

        // Back without progress (API 29-33 or 3-button), then tap the shrinking room to reopen it.
        log.appendLine("--- reopen during close")
        back(complete = true); step("back press")
        repeat(4) { step("closing") }
        capture("c-closing-before-reopen")
        val t = lastTransitions
        val card = t.geometry("kitchen").card
        rule.onRoot().performTouchInput { click(Offset(card.center.x, card.top + 40f)) }
        record("tap on closing window")
        repeat(35) { step("reopening") }
        capture("c-reopened")

        // Close the kitchen and, while it shrinks, tap the next room's card.
        log.appendLine("--- switch room during close")
        back(complete = true); step("back press")
        val livingCard = t.geometry("living").card
        // Only part of the next card shows; tap its visible part.
        val living = androidx.compose.ui.geometry.Rect(livingCard.left, livingCard.top, 1233f - 40f, livingCard.bottom)
        // The living room card can be tapped once the shrinking kitchen no longer covers it.
        val full = androidx.compose.ui.geometry.Rect(0f, 0f, 1233f, 2742f)
        while (androidx.compose.ui.geometry.lerp(t.geometry("kitchen").card, full, t.progressOf("kitchen")).contains(living.center)) {
            step("closing")
        }
        capture("d-before-switch")
        rule.onRoot().performTouchInput { click(Offset(living.center.x, living.center.y)) }
        record("tap living while kitchen closes")
        for (f in 0..34) step("switch", capture = if (f == 4) "d-switch-f04" else null)
        capture("d-living-open")
        write("timeline")
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h914dp-xxhdpi")
class RoomTransitionRemovedAnimationsProto : ProtoBase() {
    @get:Rule
    override val rule = createAndroidComposeRule<ComponentActivity>(
        effectContext = object : MotionDurationScale {
            override val scaleFactor = 0f
        },
    )

    @Test
    fun animationsRemoved() {
        start()
        record("idle home")
        rule.onNodeWithTag("card-kitchen").performClick()
        record("tap kitchen")
        repeat(4) { step("open") }
        back(started = true); step("gesture start")
        for (g in listOf(0.2f, 0.5f)) { back(progress = g); step("gesture %.2f".format(g)) }
        back(complete = true); step("release (commit)")
        repeat(4) { step("closing") }
        write("timeline-animations-removed")
    }
}
