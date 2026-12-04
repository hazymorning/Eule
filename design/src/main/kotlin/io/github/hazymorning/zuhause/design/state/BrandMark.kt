package io.github.hazymorning.zuhause.design.state

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * The app's mark, a ring around two arcs that enclose each other and a dot at rest in their middle, [size] across, in
 * the brand's colour for the theme or in [tint]. While [isTurning] the arcs turn slowly around the dot, which is how
 * the app says that it is at work, on its splash screen as here: the mark is the same after half a turn, so its
 * turning has no seam and no beginning. Only its drawing turns; nothing is laid out again.
 */
@Composable
public fun BrandMark(
    modifier: Modifier = Modifier,
    size: Dp = Sizes.mark,
    tint: Color? = null,
    isTurning: Boolean = false,
) {
    val turn = markTurn(isTurning)
    Image(
        painter = painterResource(R.drawable.brand_mark),
        contentDescription = null,
        colorFilter = tint?.let(ColorFilter::tint),
        modifier = modifier.size(size).graphicsLayer { rotationZ = turn.value },
    )
}

/** How far the mark has turned, in degrees: on and on while [isTurning], by half a turn in [Motion.markTurn]. */
@Composable
internal fun markTurn(isTurning: Boolean): State<Float> {
    if (!isTurning) return remember { mutableFloatStateOf(0f) }
    return rememberInfiniteTransition(label = "mark").animateFloat(
        initialValue = 0f,
        targetValue = HALF_TURN,
        animationSpec = infiniteRepeatable(tween(Motion.markTurn, easing = LinearEasing)),
        label = "turn",
    )
}

internal const val HALF_TURN: Float = 180f
