package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * The round badge a card, room or chip wears at its top start corner in edit mode, as on a launcher's home screen: a
 * minus takes it out of the view, a plus in the accent ([isRestore]) brings a removed one back. A ring in the canvas
 * sets it off the card it overlaps; it takes a touch anywhere on its 44 dp square. Align it at the top start of the
 * box it marks: it centres itself just inside that corner.
 */
@Composable
public fun EditBadge(
    onTap: () -> Unit,
    description: String,
    modifier: Modifier = Modifier,
    isRestore: Boolean = false,
) {
    val colours = Zuhause.colours
    val disc = if (isRestore) colours.accent else colours.inkSecondary
    val mark = if (isRestore) colours.onAccent else colours.surfaceActive
    val shift = Sizes.badgeInset - Sizes.badgeTouch / 2
    Box(
        modifier =
        modifier
            .offset(x = shift, y = shift)
            .size(Sizes.badgeTouch)
            .tappable(onTap = onTap, label = description)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(Sizes.badge)) {
            val radius = size.minDimension / 2
            drawCircle(color = colours.canvas, radius = radius)
            drawCircle(color = disc, radius = radius - Sizes.badgeRing.toPx())
            bar(colour = mark, isUpright = false)
            if (isRestore) bar(colour = mark, isUpright = true)
        }
    }
}

/** The square where the edit badge of a card that fills [bounds] takes a touch, just inside its top start corner. */
public fun Density.editBadgeTarget(bounds: Rect, layoutDirection: LayoutDirection): Rect {
    val inset = Sizes.badgeInset.toPx()
    val x = if (layoutDirection == LayoutDirection.Ltr) bounds.left + inset else bounds.right - inset
    return Rect(center = Offset(x = x, y = bounds.top + inset), radius = Sizes.badgeTouch.toPx() / 2)
}

// One bar of the minus or the plus, through the badge's centre.
private fun DrawScope.bar(colour: Color, isUpright: Boolean) {
    val half = Sizes.badgeMark.toPx() / 2
    val reach = if (isUpright) Offset(x = 0f, y = half) else Offset(x = half, y = 0f)
    drawLine(
        color = colour,
        start = center - reach,
        end = center + reach,
        strokeWidth = Sizes.badgeStroke.toPx(),
        cap = StrokeCap.Round,
    )
}
