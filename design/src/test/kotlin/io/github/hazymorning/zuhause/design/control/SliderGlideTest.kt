package io.github.hazymorning.zuhause.design.control

import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * How a drag turns into whole percents: on a tile's rail of 120 dp at one pixel per dp, so a percent is 1.2 dp of the
 * thumb's way. Moves come every 8 ms, as a 120 Hz screen reports them.
 */
class SliderGlideTest {
    private val sent = mutableListOf<Float>()
    private val felt = mutableListOf<HapticFeedbackType>()
    private val haptics =
        Haptics(
            object : HapticFeedback {
                override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                    felt += hapticFeedbackType
                }
            },
        )
    private var time = 0L

    private fun glide(from: Float): Pair<SliderSteps, SliderGlide> {
        val steps = SliderSteps(count = 100, from = from, haptics = haptics, change = { sent += it })
        return steps to SliderGlide(rail = SliderRail(width = 134f, inset = 7f), steps = steps, density = 1f, at = time)
    }

    // Moves the finger by [step] dp every 8 ms, [times] times, from [x]; returns where it ends.
    private fun SliderGlide.moveBy(step: Float, times: Int, x: Float): Float {
        var at = x
        repeat(times) {
            time += FRAME
            at += step
            move(moved = step, x = at, millis = FRAME, at = time)
        }
        return at
    }

    @Test
    fun `a fast finger moves the value as far as it moves`() {
        val (steps, glide) = glide(from = 0.5f)
        // 1.2 dp each 8 ms is 150 dp/s: 24 dp, a fifth of the rail.
        glide.start(moved = 6f, millis = 40L, x = 73f, at = 40L)
        time = 40L
        glide.moveBy(step = 1.2f, times = 15, x = 73f)
        assertEquals(70, steps.shown)
    }

    @Test
    fun `a slow finger sets single percents`() {
        val (steps, glide) = glide(from = 0.5f)
        // 0.2 dp each 8 ms is 25 dp/s: a quarter of its way counts, so a percent takes 4.8 dp.
        glide.moveBy(step = 0.2f, times = 24, x = 67f)
        assertEquals(51, steps.shown)
        glide.moveBy(step = 0.2f, times = 24, x = 71.8f)
        assertEquals(52, steps.shown)
        assertEquals(listOf(0.51f, 0.52f), sent)
        assertEquals(listOf(HapticFeedbackType.SegmentFrequentTick, HapticFeedbackType.SegmentFrequentTick), felt)
    }

    @Test
    fun `the roll of a lifting finger is taken back`() {
        time = 1_000L
        val (steps, glide) = glide(from = 0.47f)
        // The finger rests on 47 %, then rolls off: a quick shift of 3 dp in the last 16 ms before it lifts.
        glide.move(moved = 1.5f, x = 64f, millis = 300L, at = 1_300L)
        glide.move(moved = 1.5f, x = 65.5f, millis = 8L, at = 1_308L)
        val rolled = steps.shown
        glide.lift(at = 1_316L)
        assertEquals(true, rolled != 47)
        assertEquals(47, steps.shown)
    }

    @Test
    fun `a deliberate move just before lifting stays`() {
        val (steps, glide) = glide(from = 0.2f)
        // 3 dp each 8 ms, 375 dp/s, for 80 ms, and lifted at once.
        glide.moveBy(step = 3f, times = 10, x = 31f)
        val moved = steps.shown
        glide.lift(at = time + FRAME)
        assertEquals(true, moved >= 40)
        assertEquals(moved, steps.shown)
    }

    @Test
    fun `a finger past the end takes the value to it, which holds against a few dp back`() {
        val (steps, glide) = glide(from = 0.9f)
        // Slowly, the value lags the finger; past the rail's end, from 127 dp, it is 100 % all the same.
        glide.moveBy(step = 0.2f, times = 45, x = 117f)
        assertEquals(true, steps.shown < 100)
        glide.moveBy(step = 0.2f, times = 10, x = 126f)
        assertEquals(100, steps.shown)
        // Two dp back, slowly, as a finger settles: still 100 %.
        glide.moveBy(step = -0.2f, times = 10, x = 128f)
        assertEquals(100, steps.shown)
        // Further back it leaves the end.
        glide.moveBy(step = -0.2f, times = 40, x = 126f)
        assertEquals(true, steps.shown < 100)
    }

    @Test
    fun `the value that does not change is not sent again`() {
        val (steps, glide) = glide(from = 0.5f)
        glide.moveBy(step = 0.1f, times = 5, x = 67f)
        assertEquals(50, steps.shown)
        assertEquals(emptyList<Float>(), sent)
    }

    @Test
    fun `the gain is a quarter while slow and whole while fast`() {
        assertEquals(0.25f, gainAt(speed = 10f), 0.001f)
        assertEquals(1f, gainAt(speed = 400f), 0.001f)
    }

    private companion object {
        const val FRAME = 8L
    }
}
