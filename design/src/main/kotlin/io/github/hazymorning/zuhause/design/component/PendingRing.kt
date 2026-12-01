package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Strokes

/**
 * Shows that a command is under way (components 1.4): an arc turning once per `Motion.pendingSpin`
 * over a faint track, in the colour of the line it sits in and scaled with that line's text. With
 * "Remove animations" it stands still with the arc at 12 o'clock.
 */
@Composable
public fun PendingRing(colour: ColorProducer, modifier: Modifier = Modifier) {
    val turn by rememberInfiniteTransition(label = "pending").animateFloat(
        initialValue = 0f,
        targetValue = FULL_TURN,
        animationSpec = Motion.pendingSpin(),
        label = "turn",
    )
    Canvas(modifier.size(stateLineIconSize(IconSizes.ring))) {
        val width = Strokes.ring.toPx()
        val inset = width / 2
        val arcSize = Size(width = size.width - width, height = size.height - width)
        val stroke = Stroke(width = width, cap = StrokeCap.Round)
        val line = colour()
        drawCircle(
            color = line.copy(alpha = Alphas.ringTrack),
            radius = arcSize.minDimension / 2,
            style = Stroke(width),
        )
        rotate(turn) {
            drawArc(
                color = line,
                startAngle = TWELVE_O_CLOCK,
                sweepAngle = FULL_TURN * ARC,
                useCenter = false,
                topLeft = Offset(x = inset, y = inset),
                size = arcSize,
                style = stroke,
            )
        }
    }
}

private const val FULL_TURN = 360f
private const val TWELVE_O_CLOCK = -90f

// The arc's share of the circle.
private const val ARC = 0.35f
