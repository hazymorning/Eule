package proto

import android.graphics.Bitmap
import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.navigation3.runtime.NavKey
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import kotlin.math.abs

private object NoAnimations : MotionDurationScale {
    override val scaleFactor: Float = 0f
}

abstract class Scenarios(removeAnimations: Boolean) {
    @get:Rule
    val compose = if (removeAnimations) {
        createEmptyComposeRule(ComposeUiTestConfig(effectContext = NoAnimations))
    } else {
        createEmptyComposeRule()
    }

    private val out = File(checkNotNull(System.getProperty("proto.out"))).apply { mkdirs() }
    protected lateinit var activity: ComponentActivity
    protected val backStack = mutableStateListOf<NavKey>(HomeKey)
    protected val recorder = Recorder()
    private val positions = RoomCardPositions()
    private val images = Images()
    private val lines = mutableListOf<String>()
    private var frameNumber = 0
    private val values = mutableListOf<Float>()
    protected lateinit var name: String

    protected fun launch(scenario: String) {
        name = scenario
        activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { App(backStack, positions, images, recorder) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        note("start: animationsRemoved=${recorder.animationsRemoved}")
    }

    protected fun note(text: String) {
        lines += "      -- $text"
    }

    protected fun frames(count: Int, label: String = "") {
        repeat(count) {
            compose.mainClock.advanceTimeByFrame()
            ShadowLooper.idleMainLooper()
            record(label)
        }
    }

    /** Runs frames until nothing animates any more (or a limit), logging each. */
    protected fun settle(label: String = "", limit: Int = 60) {
        var still = 0
        var count = 0
        while (still < 3 && count < limit) {
            val before = progress()
            compose.mainClock.advanceTimeByFrame()
            ShadowLooper.idleMainLooper()
            record(label)
            still = if (progress() == before) still + 1 else 0
            count++
        }
    }

    private fun progress(): Float = if (recorder.roomComposed) recorder.progress?.value ?: -1f else -1f

    private fun record(label: String) {
        val p = progress()
        values += p
        lines += "%3d  t=%4dms  p=%7.4f  card1=%-5s room=%-5s home=%-5s roomCompositions=%2d  roomContentMeasures=%2d  containerLayerBlocks=%3d  stack=%s  %s".format(
            frameNumber,
            frameNumber * 16,
            p,
            positions.boundsOf(1) != null,
            recorder.roomComposed,
            recorder.homeComposed,
            recorder.roomCompositions,
            recorder.roomContentMeasures,
            recorder.containerLayerBlocks,
            backStack.joinToString(",") { if (it is RoomKey) "Room${it.room}" else "Home" },
            label,
        )
        frameNumber++
    }

    protected fun capture(file: String) {
        val bitmap = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$file.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        note("captured $file.png at p=%.3f".format(progress()))
    }

    protected fun settled() {
        ShadowLooper.idleMainLooper()
        compose.waitForIdle()
    }

    protected fun gestureStart() {
        activity.onBackPressedDispatcher.dispatchOnBackStarted(BackEventCompat(2f, 900f, 0f, BackEventCompat.EDGE_LEFT))
        settled()
    }

    protected fun gestureProgress(fraction: Float) {
        activity.onBackPressedDispatcher.dispatchOnBackProgressed(BackEventCompat(2f + fraction * 600f, 900f, fraction, BackEventCompat.EDGE_LEFT))
        settled()
    }

    protected fun gestureCancel() {
        activity.onBackPressedDispatcher.dispatchOnBackCancelled()
        settled()
    }

    protected fun backPress() {
        activity.onBackPressedDispatcher.onBackPressed()
        settled()
    }

    protected fun openFromCode(room: Int) {
        backStack.openRoom(room)
        settled()
    }

    protected fun tapCard(room: Int) = compose.onNodeWithTag("card-$room").performClick()

    @After
    fun write() {
        val jumps = values.zipWithNext().filter { (a, b) -> a >= 0f && b >= 0f }.map { (a, b) -> abs(b - a) }
        lines += "      -- largest change of p between two consecutive frames: %.4f".format(jumps.maxOrNull() ?: 0f)
        File(out, "$name.log").writeText(lines.joinToString("\n") + "\n")
        println("==== $name\n" + lines.joinToString("\n"))
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-hdpi")
class RoomTransitionTest : Scenarios(removeAnimations = false) {
    @Test
    fun openThenButtonBack() {
        launch("open-then-button-back")
        tapCard(1)
        note("tapped card 1")
        record0()
        capture("open-00")
        repeat(4) { i ->
            frames(4, "opening")
            capture("open-%02d".format((i + 1) * 4))
        }
        settle("opening")
        capture("open-end")
        backPress()
        note("back pressed (button or Android 10 to 13 gesture)")
        frames(8, "closing")
        capture("close-08")
        settle("closing")
        capture("close-end")
    }

    @Test
    fun backDuringOpen() {
        launch("back-during-open")
        tapCard(1)
        note("tapped card 1")
        frames(8, "opening")
        backPress()
        note("back pressed while opening")
        settle("reversing")
    }

    @Test
    fun predictiveBackCancelThenCommit() {
        launch("predictive-back")
        tapCard(1)
        settle("opening")
        gestureStart()
        note("back gesture started")
        frames(1, "gesture f=0.00")
        for (step in 1..10) {
            val fraction = step * 0.05f
            gestureProgress(fraction)
            frames(1, "gesture f=%.2f".format(fraction))
            if (step == 6) capture("gesture-030")
        }
        gestureCancel()
        note("gesture cancelled")
        settle("cancel")
        gestureStart()
        note("back gesture started again")
        frames(1, "gesture f=0.00")
        for (step in 1..8) {
            val fraction = step * 0.05f
            gestureProgress(fraction)
            frames(1, "gesture f=%.2f".format(fraction))
        }
        backPress()
        note("gesture committed at f=0.40")
        settle("commit")
    }

    @Test
    fun gestureDuringOpen() {
        launch("gesture-during-open")
        tapCard(1)
        note("tapped card 1")
        frames(6, "opening")
        gestureStart()
        note("back gesture started while opening")
        frames(1, "gesture f=0.00")
        for (step in 1..6) {
            val fraction = step * 0.05f
            gestureProgress(fraction)
            frames(1, "gesture f=%.2f".format(fraction))
        }
        backPress()
        note("committed")
        settle("commit")
    }

    @Test
    fun reopenDuringClose() {
        launch("reopen-during-close")
        tapCard(1)
        settle("opening")
        backPress()
        note("back pressed")
        frames(12, "closing")
        tapCard(1)
        note("tapped card 1 while the room shrinks onto it (p<0.5): stack=${backStack.joinToString()}")
        settle("reopening by tap")
        backPress()
        note("back pressed")
        frames(4, "closing")
        openFromCode(1)
        note("opened room 1 again from code at p>0.5")
        settle("reopening")
    }

    @Test
    fun tapsWhileOpening() {
        launch("taps-while-opening")
        tapCard(1)
        note("tapped card 1")
        frames(1, "opening")
        compose.onNodeWithTag("status").performTouchInput { click(Offset(10f, height / 2f)) }
        note("tap on Home outside the growing room: homeTaps=${recorder.homeTaps}")
        compose.onRoot().performTouchInput { click(Offset(24f * 1.5f + 140f * 1.5f, 400f * 1.5f)) }
        note("tap inside the growing room at p<0.5: roomLightTaps=${recorder.roomLightTaps} stack=${backStack.joinToString()}")
        settle("opening")
        compose.onNodeWithTag("light-0").performClick()
        frames(1)
        note("tap on a room light once open: roomLightTaps=${recorder.roomLightTaps}")
    }

    @Test
    fun openAnotherRoomWhileClosing() {
        launch("other-room-while-closing")
        tapCard(1)
        settle("opening")
        backPress()
        frames(14, "closing room 1")
        compose.onNodeWithTag("card-2").performTouchInput { click(Offset(90f, height / 2f)) }
        settled()
        note("tapped card 2 while room 1 closes: stack=${backStack.joinToString()}")
        frames(6, "room 2 opening")
        capture("other-room-while-closing")
        settle("room 2 opening")
    }

    @Test
    fun restoredInRoomThenGesture() {
        backStack.add(RoomKey(2))
        launch("restored-in-room")
        note("launched with the back stack Home, Room2 (as after rotation or process death)")
        frames(2, "restored")
        gestureStart()
        note("back gesture started: Home is composed now, for the first time")
        frames(1, "gesture f=0.00")
        for (step in 1..6) {
            gestureProgress(step * 0.05f)
            frames(1, "gesture f=%.2f".format(step * 0.05f))
        }
        capture("restored-gesture-030")
        backPress()
        settle("commit")
    }

    private fun record0() = frames(0)
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-hdpi")
class RoomTransitionRemovedAnimationsTest : Scenarios(removeAnimations = true) {
    @Test
    fun removeAnimations() {
        launch("remove-animations")
        tapCard(1)
        note("tapped card 1")
        frames(6, "opening")
        gestureStart()
        note("back gesture started")
        for (step in 1..6) {
            gestureProgress(step * 0.05f)
            frames(1, "gesture f=%.2f".format(step * 0.05f))
        }
        gestureCancel()
        note("gesture cancelled")
        frames(4, "cancel")
        gestureStart()
        gestureProgress(0.3f)
        frames(1, "gesture f=0.30")
        backPress()
        note("committed")
        frames(6, "commit")
    }
}
