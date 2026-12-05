package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoverColourTest {
    @Test
    fun `a picture without colour is about none`() {
        val greys = (0 until PIXELS).map { step -> Color(red = step / 255f, green = step / 255f, blue = step / 255f) }
        assertNull(coverColour(pixels(greys)))
        assertNull(coverColour(IntArray(0)))
    }

    @Test
    fun `a picture of one colour is about that colour`() {
        for (hue in 0 until FULL_TURN step HUE_STEP) {
            val colour = oklch(lightness = 0.6, chroma = 0.12, hue = hue.toDouble())
            val found = checkNotNull(coverColour(pixels(List(PIXELS) { colour }))).toOklch()
            assertTrue("hue $hue is found as ${found.hue}", hueTurn(hue.toDouble(), found.hue) < NEAR)
        }
    }

    @Test
    fun `a bright sign on a grey ground speaks louder than the ground`() {
        val ground = List(PIXELS * 9 / 10) { Color(red = 0.35f, green = 0.35f, blue = 0.36f) }
        val sign = List(PIXELS / 10) { oklch(lightness = 0.65, chroma = 0.2, hue = RED) }
        val found = checkNotNull(coverColour(pixels(ground + sign))).toOklch()
        assertTrue(hueTurn(RED, found.hue) < NEAR)
    }

    @Test
    fun `of two colours the one with more of the picture wins, whatever lies on the border of two steps`() {
        val more = List(PIXELS * 2 / 3) { oklch(lightness = 0.6, chroma = 0.12, hue = BORDER) }
        val less = List(PIXELS / 3) { oklch(lightness = 0.6, chroma = 0.12, hue = BORDER + HALF_TURN) }
        val found = checkNotNull(coverColour(pixels(more + less))).toOklch()
        assertTrue(hueTurn(BORDER, found.hue) < NEAR)
    }

    @Test
    fun `black, white and what shows through say nothing`() {
        val edges = List(PIXELS) { index -> if (index % 2 == 0) Color.Black else Color.White }
        val clear = List(PIXELS) { Color.Red.copy(alpha = 0.2f) }
        assertNull(coverColour(pixels(edges + clear)))
    }

    @Test
    fun `the wash keeps the cover's hue with little of its colour in either theme`() {
        val seed = oklch(lightness = 0.6, chroma = 0.25, hue = RED)
        for (isDark in listOf(true, false)) {
            val wash = coverWash(seed, isDark).toOklch()
            assertTrue(hueTurn(RED, wash.hue) < NEAR)
            assertTrue(wash.chroma <= MOST_WASH)
            assertEquals(isDark, wash.lightness < 0.5)
        }
    }

    private fun pixels(colours: List<Color>): IntArray = colours.map { it.toArgb() }.toIntArray()

    private companion object {
        const val PIXELS = 240
        const val FULL_TURN = 360
        const val HUE_STEP = 20
        const val HALF_TURN = 180.0
        const val RED = 25.0

        // A hue on the border of two of the steps the hues are weighed in.
        const val BORDER = 150.0
        const val NEAR = 8.0
        const val MOST_WASH = 0.075
    }
}
