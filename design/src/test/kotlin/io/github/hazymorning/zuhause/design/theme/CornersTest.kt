package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.sqrt
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * How round a shape is in another, at every roundness the slider in Settings offers: as round as the shape around it
 * less the gap between them, so that the gap runs on round the corner as wide as along the sides, but never less than
 * half as round as the shape around it, as a corner far sharper than the one around it reads as pinched. The gap at a
 * corner is measured as it is drawn, from arc to arc along the corner's diagonal. And no face is rounder than a third
 * of its shorter side, however small, so that none reads as a pill or a disc.
 */
class CornersTest {
    @Test
    fun `a shape in another is as round as that one less the gap, but at least half as round`() {
        assertEquals(24.dp, nested(outer = 28.dp, gap = 4.dp))
        // A block in a sheet: by the difference alone 8, a quarter of the sheet's 32, which reads as pinched.
        assertEquals(16.dp, nested(outer = 32.dp, gap = 24.dp))
        assertEquals(12.dp, nested(outer = 32.dp, gap = 24.dp, most = 12.dp))
        // Where the difference is rounder than the most, the difference holds: any less would pinch the gap.
        assertEquals(32.dp, nested(outer = 36.dp, gap = 4.dp, most = 12.dp))
        assertEquals(0.dp, nested(outer = 0.dp, gap = 16.dp))
    }

    @Test
    fun `the corners until the user chooses others`() {
        val corners = Corners.Default
        assertEquals(24.dp, corners.card)
        assertEquals(12.dp, corners.control)
        assertEquals(32.dp, corners.sheet)
        assertEquals(16.dp, corners.block)
    }

    @Test
    fun `no corner pinches the gap to the corner around it, and none is less than half as round`() {
        (Corners.LEAST.value.toInt()..Corners.MOST.value.toInt()).map(Corners::of).forEach { corners ->
            val sheet = corners.sheet
            val block = corners.block
            val most = Corners.CONTROL_MOST
            listOf(
                Nesting("a control on a card", corners.card, Spacing.inset, corners.control, most),
                Nesting("a block in a sheet", sheet, Spacing.sheet, block),
                Nesting("a control in a sheet", sheet, Spacing.sheet, controlIn(sheet, Spacing.sheet)),
                Nesting("a control in a block", block, Spacing.inset, controlIn(block, Spacing.inset)),
            ).forEach { nesting ->
                val what = "${nesting.what}, a card ${corners.card} round"
                val atCorner = gapAtCorner(nesting.outer, nesting.gap, nesting.inner)
                assertTrue("$what: the gap at the corner, $atCorner", atCorner >= nesting.gap.value - TOLERANCE)
                val least = minOf(nesting.outer / 2, nesting.most)
                assertTrue("$what: ${nesting.inner}, at least $least", nesting.inner >= least)
                // Where the difference alone is at least as round as that, the gap runs on round the corner as wide.
                if (nesting.outer - nesting.gap >= least) assertEquals(what, nesting.gap.value, atCorner, TOLERANCE)
            }
        }
    }

    @Test
    fun `at the default a gap narrower than the corner around it is at most a seventh wider at the corner`() {
        val corners = Corners.Default
        // A block at a sheet's margin of 24 in its corner of 32 is the widest: 27.3 dp at the corner.
        listOf(
            Triple(corners.card, Spacing.inset, corners.control),
            Triple(corners.sheet, Spacing.sheet, corners.block),
            Triple(corners.sheet, Spacing.sheet, controlIn(corners.sheet, Spacing.sheet)),
        ).forEach { (outer, gap, inner) ->
            val wider = gapAtCorner(outer, gap, inner) / gap.value
            assertTrue("$inner in $outer at $gap: $wider", wider <= 1f + 1f / 7 + TOLERANCE)
        }
    }

    @Test
    fun `no face is rounder than a third of its shorter side`() {
        val density = Density(1f)
        val round = { corner: Dp, size: Size -> rounded(corner).topStart.toPx(size, density) }
        assertEquals(12f, round(12.dp, Size(width = 320f, height = 36f)), TOLERANCE)
        assertEquals(8f, round(12.dp, Size(width = 24f, height = 24f)), TOLERANCE)
        assertEquals(2f, round(3.dp, Size(width = 6f, height = 6f)), TOLERANCE)
        assertEquals(0f, round(0.dp, Size(width = 40f, height = 40f)), TOLERANCE)
        (Corners.LEAST.value.toInt()..Corners.MOST.value.toInt()).map(Corners::of).forEach { corners ->
            val faces = listOf(Sizes.badgeDot, Sizes.badgeCount, Sizes.groupMark, Sizes.moodDisc, Sizes.switchMark)
            (faces + listOf(Sizes.tileAction, Sizes.button, Sizes.control, Sizes.touch)).forEach { side ->
                listOf(corners.card, corners.control, corners.sheet, corners.block).forEach { corner ->
                    val taken = round(corner, Size(side.value, side.value))
                    assertTrue("$corner on $side: $taken", taken <= side.value / 3 + TOLERANCE)
                }
            }
        }
    }

    private class Nesting(val what: String, val outer: Dp, val gap: Dp, val inner: Dp, val most: Dp = Dp.Infinity)

    // A control's corner where it stands [gap] in from a corner of [outer], as the screens take it (Radii.control): as
    // a block's there, so that the two share one corner side by side.
    private fun controlIn(outer: Dp, gap: Dp): Dp = nested(outer, gap)

    // The gap between a shape whose corner is [outer] and one [gap] in from its edges whose corner is [inner], at the
    // corner: from the outer arc to the inner along the corner's diagonal, which runs through both arcs' centres.
    private fun gapAtCorner(outer: Dp, gap: Dp, inner: Dp): Float {
        val root = sqrt(2f)
        val outerArc = outer.value * root - outer.value
        val innerArc = (gap.value + inner.value) * root - inner.value
        return innerArc - outerArc
    }

    private companion object {
        const val TOLERANCE = 0.001f
    }
}
