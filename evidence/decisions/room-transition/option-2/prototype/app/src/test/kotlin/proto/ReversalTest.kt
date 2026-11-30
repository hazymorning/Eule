package proto

import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import androidx.navigation3.runtime.NavKey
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

/** Button back at different moments of the open, for three open curves: how far p moves per frame. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w400dp-h860dp-hdpi")
class ReversalTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun reversal() {
        val curves = listOf(
            "standard (0.2,0,0,1)" to CubicBezierEasing(0.2f, 0f, 0f, 1f),
            "emphasized decelerate (0.05,0.7,0.1,1)" to CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f),
            "linear" to LinearEasing,
        )
        val lines = mutableListOf<String>()
        val backStack = mutableStateListOf<NavKey>(HomeKey)
        val recorder = Recorder()
        val activity = Robolectric.buildActivity(ComponentActivity::class.java).setup().get()
        activity.setContent { App(backStack, RoomCardPositions(), Images(), recorder) }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        fun frame(): Float {
            compose.mainClock.advanceTimeByFrame()
            ShadowLooper.idleMainLooper()
            return if (recorder.roomComposed) recorder.progress?.value ?: -1f else -1f
        }
        for ((name, easing) in curves) {
            RoomOpenEasing = easing
            val opening = mutableListOf<Float>()
            for (interrupt in listOf(2, 3, 4, 6, 8, 12, 16)) {
                backStack.openRoom(1)
                ShadowLooper.idleMainLooper(); compose.waitForIdle()
                val values = mutableListOf<Float>()
                repeat(interrupt) { values += frame() }
                val atInterrupt = values.last()
                activity.onBackPressedDispatcher.onBackPressed()
                ShadowLooper.idleMainLooper(); compose.waitForIdle()
                val after = mutableListOf(atInterrupt)
                var guard = 0
                while (guard++ < 60) { val p = frame(); if (p < 0f) break; after += p }
                repeat(5) { frame() }
                val step = after.zipWithNext().maxOf { (a, b) -> abs(b - a) }
                val frames = after.size - 1
                if (interrupt == 16) opening += values
                lines += "%-40s back at frame %2d (p=%.3f): back at the card after %2d frames, largest step %.3f".format(name, interrupt, atInterrupt, frames, step)
            }
            // Largest step of an uninterrupted open, for comparison.
            backStack.openRoom(1); ShadowLooper.idleMainLooper(); compose.waitForIdle()
            val open = mutableListOf<Float>()
            repeat(30) { open += frame() }
            lines += "%-40s uninterrupted open: largest step %.3f".format(name, open.filter { it >= 0f }.zipWithNext().maxOf { (a, b) -> abs(b - a) })
            activity.onBackPressedDispatcher.onBackPressed(); ShadowLooper.idleMainLooper(); compose.waitForIdle()
            repeat(40) { frame() }
        }
        File(System.getProperty("proto.out"), "reversal.log").writeText(lines.joinToString("\n") + "\n")
        println(lines.joinToString("\n"))
    }
}
