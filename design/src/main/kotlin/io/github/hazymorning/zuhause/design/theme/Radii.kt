package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.coerceIn
import androidx.compose.ui.unit.dp

/**
 * The corners: one radius for each depth, so that every corner runs parallel to the corner around it. What lies in a
 * surface's corner stands as far in from its edges there as anywhere else, a card's inset ([Spacing.inset]) or a
 * sheet's margin ([Spacing.page]), and the surface is that much rounder than what lies there: the gap between the two
 * curves is the gap between their straight edges. Every shape of a depth has the same corner, whatever its size, and
 * how round they all are is chosen in Settings ([Corners]). Only what is round by its nature keeps its circle: the
 * remote's D-pad, the colour wheel and the points of a chart.
 */
public object Radii {
    /**
     * Every control and every small face: a button, a key, a field, a chip, a slider, a segment of tabs, a card's icon
     * box and cover, a swatch, the grip of edit mode; and in a sheet every block as well ([sheet]).
     */
    public val control: Dp
        @Composable @ReadOnlyComposable
        get() = LocalCorners.current.control

    /**
     * A card, a tile, a room's card and every block on a page, such as a group of Settings: what it holds stands
     * [Spacing.inset] in, a control at its corner, so it is that much rounder than a control.
     */
    public val card: Dp
        @Composable @ReadOnlyComposable
        get() = LocalCorners.current.card

    /**
     * A sheet: what it holds stands its margin in ([Spacing.page]), its close button in its corner, so it is that much
     * rounder than a control. A block in a sheet lies at its corner as a control does, and is as round.
     */
    public val sheet: Dp
        @Composable @ReadOnlyComposable
        get() = LocalCorners.current.sheet

    /**
     * A mark too small for a control's corner: a tab's count, and the short arc that turns while something loads,
     * around a glyph rather than a control. A tab's dot is half as round.
     */
    public val mark: Dp
        @Composable @ReadOnlyComposable
        get() = LocalCorners.current.mark
}

/**
 * How round the corners are, as the user chose in Settings: the corner of a [card], from square ([LEAST]) to round
 * ([MOST]). Every other corner follows from it, so that they stay parallel however round they are: a control lies a
 * card's inset in from a card's corner and is that much less round, down to square; a sheet holds its controls its
 * margin in and is that much rounder than they are; a mark is half as round as a control.
 */
@Immutable
public data class Corners(val card: Dp) {
    public val control: Dp get() = (card - Spacing.inset).coerceAtLeast(0.dp)
    public val sheet: Dp get() = card + Spacing.page - Spacing.inset
    public val mark: Dp get() = control / 2

    /** How far from square to round this is, from 0 to 1, as the slider in Settings shows it. */
    public val share: Float get() = (card - LEAST) / (MOST - LEAST)

    public companion object {
        /** The corners until the user chooses others: a card 24 round, a control 8. */
        public val Default: Corners = Corners(24.dp)

        /** The squarest and the roundest a card may be. */
        public val LEAST: Dp = 0.dp
        public val MOST: Dp = 32.dp

        /** The steps from square to round on the slider in Settings: one for each whole dp. */
        public val STEPS: Int = (MOST - LEAST).value.toInt()

        /** The corners [share] of the way from square to round, to the whole dp. */
        public fun at(share: Float): Corners = Corners((LEAST + (MOST - LEAST) * share).value.roundDp())

        /** The corners a card [card] dp round names, within what they may be. */
        public fun of(card: Int): Corners = Corners(card.dp.coerceIn(LEAST, MOST))
    }
}

private fun Float.roundDp(): Dp = Math.round(this).dp

/** Lays [content] with [corners], such as while they are chosen in Settings, before they are kept. */
@Composable
public fun WithCorners(corners: Corners, content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalCorners provides corners, content = content)
}

internal val LocalCorners = compositionLocalOf { Corners.Default }
