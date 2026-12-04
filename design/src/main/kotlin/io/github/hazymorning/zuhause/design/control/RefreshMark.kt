package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The mark a pull to refresh shows above a page: a thin arc in the secondary ink that fades in and grows as the page is
 * pulled ([progress], from 0 to 1 where a release refreshes), and that turns on its own while the page loads
 * ([isTurning]).
 */
@Composable
public fun RefreshMark(progress: () -> Float, isTurning: Boolean, modifier: Modifier = Modifier) {
    val colour = Zuhause.colours.textSecondary
    val turning = rememberInfiniteTransition(label = "refresh")
    val angle =
        turning.animateFloat(
            initialValue = 0f,
            targetValue = FULL_TURN,
            animationSpec = infiniteRepeatable(tween(TURN_MILLIS, easing = LinearEasing)),
            label = "angle",
        )
    Canvas(modifier.size(Sizes.refreshMark)) {
        val shown = if (isTurning) 1f else progress().coerceIn(0f, 1f)
        val stroke = Sizes.refreshStroke.toPx()
        val start = if (isTurning) angle.value else shown * PULL_TURN
        drawArc(
            color = colour.copy(alpha = shown),
            startAngle = start - QUARTER_TURN,
            sweepAngle = if (isTurning) TURNING_SWEEP else MOST_SWEEP * shown,
            useCenter = false,
            topLeft = Offset(stroke / 2, stroke / 2),
            size = Size(size.width - stroke, size.height - stroke),
            style = Stroke(width = stroke, cap = StrokeCap.Round),
        )
    }
}

private const val FULL_TURN = 360f
private const val QUARTER_TURN = 90f
private const val TURN_MILLIS = 900

// The arc grows to this much of a circle as the pull goes on, turning a little with it; it turns with this much.
private const val MOST_SWEEP = 300f
private const val PULL_TURN = 120f
private const val TURNING_SWEEP = 270f
