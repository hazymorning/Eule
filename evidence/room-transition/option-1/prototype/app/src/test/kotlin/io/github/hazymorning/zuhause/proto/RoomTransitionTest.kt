package io.github.hazymorning.zuhause.proto

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.activity.ComponentActivity
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.ComposeUiTestConfig
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.AndroidComposeTestRule
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.runtime.CompositionLocalProvider
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigationevent.DirectNavigationEventInput
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventDispatcherOwner
import androidx.test.ext.junit.rules.ActivityScenarioRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.Locale
import kotlin.math.abs

private val out = File(System.getProperty("render.dir", "build/renders")).also { it.mkdirs() }

class Recorder : Probe() {
    val last = linkedMapOf<String, Rect>()
    val compositions = linkedMapOf<String, Int>()
    val taps = mutableListOf<String>()

    override fun bounds(name: String, rect: Rect) {
        last[name] = rect
    }

    override fun composed(name: String) {
        compositions[name] = (compositions[name] ?: 0) + 1
    }

    override fun tapped(name: String) {
        taps += name
    }
}

private fun photo(seed: Int): Pair<Bitmap, Bitmap> {
    val w = 1080
    val h = 2340
    val top = listOf(0xFF6B4E3D, 0xFF3D5A6B, 0xFF5A6B3D)[seed % 3].toInt()
    val bottom = listOf(0xFF2B1E17, 0xFF17222B, 0xFF222B17)[seed % 3].toInt()
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = Canvas(bmp)
    val p = Paint(Paint.ANTI_ALIAS_FLAG)
    p.shader = LinearGradient(0f, 0f, 0f, h.toFloat(), top, bottom, Shader.TileMode.CLAMP)
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
    p.shader = RadialGradient(780f, 700f, 420f, 0xFFFFE2A8.toInt(), 0x00FFE2A8, Shader.TileMode.CLAMP)
    c.drawCircle(780f, 700f, 420f, p)
    p.shader = null
    p.color = 0xFF1A1410.toInt()
    c.drawRect(120f, 1300f, 960f, 1700f, p) // a sofa
    p.color = 0xFFCFC6B8.toInt()
    c.drawRect(160f, 300f, 520f, 1000f, p) // a window
    val soft = Bitmap.createScaledBitmap(bmp, w / 16, h / 16, true)
    return bmp to soft
}

private fun rooms(): List<ProtoRoom> =
    listOf("Living room", "Kitchen", "Bedroom").mapIndexed { i, name ->
        val (sharp, soft) = photo(i)
        ProtoRoom(
            id = i + 1,
            name = name,
            sharp = sharp.asImageBitmap(),
            soft = soft.asImageBitmap(),
            surface = listOf(Color(0xFF3A2E27), Color(0xFF27313A), Color(0xFF2F3A27))[i],
            onSurface = listOf(Color(0xFFF3E9E1), Color(0xFFE1EAF3), Color(0xFFE9F3E1))[i],
        )
    }

abstract class Scenario {
    abstract val compose: AndroidComposeTestRule<ActivityScenarioRule<ComponentActivity>, ComponentActivity>
    val recorder = Recorder()
    lateinit var backStack: NavBackStack<NavKey>
    private var clockMs = 0L
    private val lines = mutableListOf<String>()

    fun start(gestureAware: Boolean = true) {
        val rooms = rooms()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            backStack = rememberNavBackStack(HomeKey)
            CompositionLocalProvider(LocalProbe provides recorder) {
                ProtoApp(rooms, backStack, gestureAware)
            }
        }
        frames(3)
        clockMs = 0
    }

    fun frames(n: Int, log: String? = null) {
        repeat(n) {
            val before = recorder.compositions.toMap()
            compose.mainClock.advanceTimeByFrame()
            compose.waitForIdle()
            clockMs += 16
            if (log != null) line(log, before)
        }
    }

    fun line(label: String, before: Map<String, Int> = recorder.compositions.toMap()) {
        val r = recorder.last
        fun f(k: String) = r[k]?.let { String.format(Locale.ROOT, "%5.0f %5.0f %5.0f %5.0f", it.left, it.top, it.width, it.height) } ?: "    -     -     -     -"
        val delta = recorder.compositions.entries.filter { (before[it.key] ?: 0) != it.value }
            .joinToString(" ") { "${it.key}+${it.value - (before[it.key] ?: 0)}" }
        lines += String.format(
            Locale.ROOT,
            "%-14s t=%4d | room.container %s | room.backdrop %s | room.name %s | card.name %s | room2.backdrop %s | %s",
            label, clockMs, f("room.container-1"), f("room.backdrop-1"), f("room.name-1"), f("card.name-1"), f("room.backdrop-2"), delta,
        )
    }

    fun note(text: String) {
        lines += "# $text"
    }

    fun png(name: String) {
        val bmp = compose.onRoot().captureToImage().asAndroidBitmap()
        File(out, "$name.png").outputStream().use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    fun save(name: String) {
        File(out, "$name.log").writeText(lines.joinToString("\n") + "\n")
    }

    fun input(): DirectNavigationEventInput {
        val input = DirectNavigationEventInput()
        compose.runOnUiThread {
            (compose.activity as NavigationEventDispatcherOwner).navigationEventDispatcher.addInput(input)
        }
        return input
    }

    fun gesture(p: Float) = NavigationEvent(swipeEdge = NavigationEvent.EDGE_LEFT, progress = p, touchX = 1233f * p, touchY = 1300f)

    /** Taps the screen where [name] was last laid out, whatever is on top there now. */
    fun tapAt(name: String) {
        val c = recorder.last.getValue(name).center
        compose.onRoot().performTouchInput { click(c) }
    }

    fun clickTag(tag: String) {
        compose.onNodeWithTag(tag, useUnmergedTree = true).performClick()
    }

    /** Fraction of the way from card height to full height, from the recorded room container. */
    fun grown(): Float {
        val c = recorder.last["room.backdrop-1"] ?: return Float.NaN
        val card = 1200f
        val full = compose.onRoot().fetchSemanticsNodeHeight()
        return (c.height - card) / (full - card)
    }

    private fun androidx.compose.ui.test.SemanticsNodeInteraction.fetchSemanticsNodeHeight(): Float =
        fetchSemanticsNode().size.height.toFloat()
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RoomTransitionTest : Scenario() {
    @get:Rule
    override val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun open() {
        start()
        png("open-00-home")
        line("home")
        clickTag("card-1")
        line("tap")
        for (i in 1..40) {
            frames(1, "open f$i")
            if (i in listOf(2, 4, 6, 9, 14, 20)) png("open-%02d".format(i))
        }
        png("open-99-room")
        note("taps: ${recorder.taps}")
        save("open")
    }

    @Test
    fun pop() {
        start()
        clickTag("card-1")
        frames(60)
        line("settled")
        compose.runOnUiThread { backStack.removeLastOrNull() }
        for (i in 1..40) {
            frames(1, "pop f$i")
            if (i in listOf(2, 4, 6, 9, 14, 32, 33, 34, 35)) png("pop-%02d".format(i))
        }
        png("pop-99-home")
        save("pop")
    }

    @Test
    fun predictiveBackLinear() = predictiveBack(gestureAware = true, name = "gesture-linear")

    @Test
    fun predictiveBackSpring() = predictiveBack(gestureAware = false, name = "gesture-spring")

    private fun predictiveBack(gestureAware: Boolean, name: String) {
        start(gestureAware)
        clickTag("card-1")
        frames(60)
        line("settled")
        val input = input()
        compose.runOnUiThread { input.backStarted(gesture(0f)) }
        frames(2, "started")
        var p = 0.05f
        while (p <= 0.951f) {
            val pp = p
            compose.runOnUiThread { input.backProgressed(gesture(pp)) }
            frames(1, String.format(Locale.ROOT, "p=%.2f", pp))
            note(String.format(Locale.ROOT, "progress %.2f grown %.3f", pp, grown()))
            if (abs(pp - 0.25f) < 0.01f || abs(pp - 0.5f) < 0.01f || abs(pp - 0.75f) < 0.01f) {
                png(String.format(Locale.ROOT, "%s-p%02d", name, (pp * 100).toInt()))
            }
            p += 0.05f
        }
        compose.runOnUiThread { input.backCancelled() }
        frames(40, "cancelled")
        png("$name-cancelled")
        note("backStack after cancel: ${backStack.toList()}")
        compose.runOnUiThread { input.backStarted(gesture(0f)) }
        frames(1, "started2")
        for (q in listOf(0.2f, 0.4f, 0.6f)) {
            compose.runOnUiThread { input.backProgressed(gesture(q)) }
            frames(1, "p2=$q")
        }
        compose.runOnUiThread { input.backCompleted() }
        frames(40, "completed")
        png("$name-completed")
        note("backStack after complete: ${backStack.toList()}; compositions ${recorder.compositions}")
        save(name)
    }

    @Test
    fun interruptAndRetarget() = interrupt("interrupt", hidePopped = true)

    @Test
    fun interruptAndRetargetGhost() = interrupt("interrupt-ghost", hidePopped = false)

    private fun interrupt(name: String, hidePopped: Boolean) {
        HIDE_POPPED = hidePopped
        start()
        clickTag("card-1")
        frames(8, "open")
        note("back pressed at 128 ms of the open")
        compose.runOnUiThread { backStack.removeLastOrNull() }
        frames(6, "pop")
        png("$name-pop-f6")
        note("tap on Kitchen card at 96 ms of the pop")
        clickTag("card-2")
        for (i in 1..6) {
            frames(1, "retarget")
            png("$name-retarget-f$i")
        }
        frames(34, "retarget")
        png("$name-retarget-end")
        note("backStack: ${backStack.toList()}; taps ${recorder.taps}")
        save(name)
        HIDE_POPPED = true
    }

    @Test
    fun tapsDuringTransition() = taps("taps", hitArea = true)

    @Test
    fun tapsWithoutHitArea() = taps("taps-nohitarea", hitArea = false)

    private fun taps(name: String, hitArea: Boolean) {
        HIT_AREA = hitArea
        start()
        line("home")
        clickTag("card-1")
        frames(3)
        note("open +48 ms: tap where Home's favourite is (beside the growing room)")
        tapAt("home.favourite")
        frames(1)
        note("taps ${recorder.taps}")
        frames(4)
        note("open +128 ms: tap room light")
        clickTag("room-light")
        frames(1)
        note("taps ${recorder.taps}")
        frames(60)
        compose.runOnUiThread { backStack.removeLastOrNull() }
        for (ms in listOf(16, 48, 96, 160)) {
            frames(if (ms == 16) 1 else (ms - lastPopMs) / 16, "pop")
            lastPopMs = ms
            note("pop +$ms ms: tap where Home's favourite is, ${recorder.last["home.favourite"]}")
            tapAt("home.favourite")
            note("taps ${recorder.taps}")
        }
        frames(40)
        note("taps ${recorder.taps}; backStack ${backStack.toList()}")
        save(name)
        HIT_AREA = true
    }

    private var lastPopMs = 16
}

private object NoAnimations : MotionDurationScale {
    override val scaleFactor: Float = 0f
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w411dp-h891dp-xxhdpi")
class RoomTransitionRemovedTest : Scenario() {
    @get:Rule
    override val compose = createAndroidComposeRule<ComponentActivity>(ComposeUiTestConfig(effectContext = NoAnimations))

    @Test
    fun animationsRemoved() {
        start()
        line("home")
        clickTag("card-1")
        frames(3, "open")
        png("removed-open-f3")
        val input = input()
        compose.runOnUiThread { input.backStarted(gesture(0f)) }
        frames(1, "started")
        for (q in listOf(0.25f, 0.5f, 0.75f)) {
            compose.runOnUiThread { input.backProgressed(gesture(q)) }
            frames(1, "p=$q")
        }
        png("removed-gesture-p75")
        compose.runOnUiThread { input.backCompleted() }
        frames(3, "completed")
        png("removed-completed-f3")
        note("backStack ${backStack.toList()}")
        save("removed")
    }
}
