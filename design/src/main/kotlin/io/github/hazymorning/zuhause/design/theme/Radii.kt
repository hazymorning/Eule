package io.github.hazymorning.zuhause.design.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.ZeroCornerSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceAtLeast
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/**
 * The corners. A shape that lies in another rounded shape takes its corner from that one, by one rule ([nested]), the
 * rule of Apple's concentric corners with a minimum radius: as round as the shape around it less the gap between their
 * edges, so that both curves turn about one centre, but never less than half as round as the shape around it. Where
 * the gap is narrow beside the corner around it, the difference holds and the gap is as wide at the corner as at the
 * sides. Where the gap is wide, as a sheet's margin is beside a sheet's corner, the difference would leave a corner far
 * sharper than the one around it, 8 dp in a sheet's 32, and half that corner holds instead, its gap at the corner a
 * little wider than at its sides, 27.3 dp beside 24. A surface hands its corner and its inset on to what it holds
 * ([Enclosed]): a sheet, and a block that holds controls. How round a card is on the page is chosen in Settings
 * ([Corners]); every other corner follows from it. Whatever a corner comes to, a face takes no more of it than a third
 * of its shorter side ([rounded]), so that none reads as a pill or a disc. Only what is round by its nature keeps its
 * circle: the remote's D-pad, the colour wheel and the points of a chart.
 */
public object Radii {
    /**
     * A surface: a card, a tile, a room's card and every block on the page, such as a group of Settings, take a card's
     * corner ([Corners.card]); in a rounded surface ([Enclosed]), such as a block in a sheet, a surface is nested in
     * that surface's corner ([nested]).
     */
    public val card: Dp
        @Composable @ReadOnlyComposable
        get() = LocalEnclosure.current?.let { nested(it.corner, it.inset) } ?: LocalCorners.current.card

    /**
     * Every control and every small face: a button, a key, a field, a chip, a slider, a segment of tabs, a card's icon
     * box and cover, a swatch, the grip of edit mode. On the page, as on a card, it is no rounder than a third of a
     * button ([Corners.control]); in a rounded surface ([Enclosed]), such as a sheet or a group, it is nested in that
     * surface's corner as a block there is ([card]), so that a control and a block side by side, as a sheet's slider
     * over a row of a group, share one corner. Its face takes no more of it than a third of its shorter side
     * ([rounded]), so that no control reads as a pill.
     */
    public val control: Dp
        @Composable @ReadOnlyComposable
        get() = LocalEnclosure.current?.let { nested(it.corner, it.inset) } ?: LocalCorners.current.control

    /** A sheet ([Corners.sheet]): it floats over the screens, so nothing around it rounds it. */
    public val sheet: Dp
        @Composable @ReadOnlyComposable
        get() = LocalCorners.current.sheet

    /**
     * A mark too small for a control's corner, half a control's: a tab's count, and the short arc that turns while
     * something loads, around a glyph rather than a control. A tab's dot is half as round.
     */
    public val mark: Dp
        @Composable @ReadOnlyComposable
        get() = control / 2
}

/**
 * The corner of a shape that stands [gap] in from the edge of a shape whose corner is [outer]: [outer] less [gap], so
 * that both corners turn about one centre and the gap runs on round the corner as wide as along the sides; but never
 * less than half of [outer], as a corner far sharper than the one around it reads as pinched, and that half no more
 * than [most], for a shape that must not grow too round; [outer] less [gap] holds over [most] all the same, as any less
 * would pinch the gap at the corner. Never under square.
 */
public fun nested(outer: Dp, gap: Dp, most: Dp = Dp.Infinity): Dp =
    maxOf(outer - gap, minOf(outer / 2, most)).coerceAtLeast(0.dp)

/**
 * The shape of every rounded face in the kit and the app: [corner] at each of its corners, but no more than a third of
 * its shorter side ([roundOf]), so that no face, however small, reads as a pill or a disc. Only what is round by its
 * nature is round otherwise ([RoundShape]): the remote's D-pad, the colour wheel and the points of a chart, and what a
 * finger turns or takes as a knob: play, a stepper's keys and a switch.
 */
public fun rounded(corner: Dp): RoundedCornerShape = RoundedCornerShape(AtMostAThird(corner))

/**
 * The shape of a face that stands on the screen's foot, as a sheet docked there on a phone: [rounded]'s corner at its
 * top corners, square at its foot, which the screen's edge ends.
 */
public fun roundedTop(corner: Dp): RoundedCornerShape =
    RoundedCornerShape(
        topStart = AtMostAThird(corner),
        topEnd = AtMostAThird(corner),
        bottomEnd = ZeroCornerSize,
        bottomStart = ZeroCornerSize,
    )

/** The shape of what is round by its nature ([rounded]): a disc, or a pill where it is longer than it is tall. */
public val RoundShape: Shape = CircleShape

/** The corner of a face [side] across at its shortest that would take [corner]: no more than a third of [side]. */
public fun roundOf(corner: Dp, side: Dp): Dp = minOf(corner, side / ROUNDEST)

/** [roundOf] in pixels, for a face that is drawn rather than shaped. */
public fun roundOf(corner: Float, side: Float): Float = minOf(corner, side / ROUNDEST)

// How many times its corner a face's shorter side is at the least.
private const val ROUNDEST = 3f

// A corner of [corner], but no more than a third of the shorter side of the face it rounds.
@Immutable
private data class AtMostAThird(private val corner: Dp) : CornerSize {
    override fun toPx(shapeSize: Size, density: Density): Float =
        roundOf(with(density) { corner.toPx() }, shapeSize.minDimension)
}

/**
 * How round the corners are, as the user chose in Settings: the corner of a [card] on the page, from square ([LEAST])
 * to round ([MOST]). Every other corner follows from it by the one rule ([nested]): a control lies a card's inset in
 * from a card's corner ([control]); a sheet holds what lies at its margin as a card holds what lies at its inset, as
 * much rounder than a card as its margin is wider ([sheet]); a block in a sheet lies its margin in from its corner
 * ([block]).
 */
@Immutable
public data class Corners(val card: Dp) {
    /** A control on a card, and on the page, where nothing else holds it: a card's inset into a card's corner. */
    public val control: Dp get() = nested(card, Spacing.inset, most = CONTROL_MOST)

    /** A sheet: a card's corner, and as much more as a sheet's margin is wider than a card's inset. */
    public val sheet: Dp get() = card + Spacing.sheet - Spacing.inset

    /** A block in a sheet, such as a group of rows: a sheet's margin into a sheet's corner. */
    public val block: Dp get() = nested(sheet, Spacing.sheet)

    /** How far from square to round this is, from 0 to 1, as the slider in Settings shows it. */
    public val share: Float get() = (card - LEAST) / (MOST - LEAST)

    public companion object {
        /** The corners until the user chooses others: a card 24 round, a control 12, a sheet 32, a block in it 16. */
        public val Default: Corners = Corners(24.dp)

        /** The squarest and the roundest a card may be. */
        public val LEAST: Dp = 0.dp
        public val MOST: Dp = 32.dp

        /** The roundest a control grows where nothing pinches it: a third of a button, so that none reads as a pill. */
        public val CONTROL_MOST: Dp = Sizes.button / 3

        /** The steps from square to round on the slider in Settings: one for each whole dp. */
        public val STEPS: Int = (MOST - LEAST).value.toInt()

        /** The corners [share] of the way from square to round, to the whole dp. */
        public fun at(share: Float): Corners = Corners((LEAST + (MOST - LEAST) * share).value.roundDp())

        /** The corners a card [card] dp round names, within what they may be. */
        public fun of(card: Int): Corners = Corners(card.dp.coerceIn(LEAST, MOST))
    }
}

private fun Float.roundDp(): Dp = Math.round(this).dp

/** A rounded surface as what it holds sees it: its [corner], and how far in from its edge what it holds stands. */
@Immutable
public class Enclosure(public val corner: Dp, public val inset: Dp)

/**
 * Lays [content] in a rounded surface whose corner is [corner] and whose content stands [inset] in from its edge, so
 * that every corner in it is nested in that one ([Radii]).
 */
@Composable
public fun Enclosed(corner: Dp, inset: Dp, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEnclosure provides Enclosure(corner, inset), content = content)
}

/** Lays [content] with [corners], such as while they are chosen in Settings, before they are kept. */
@Composable
public fun WithCorners(corners: Corners, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCorners provides corners, content = content)
}

internal val LocalCorners = compositionLocalOf { Corners.Default }

// The rounded surface around what is drawn now; nothing on the page itself.
private val LocalEnclosure = staticCompositionLocalOf<Enclosure?> { null }
