package io.github.hazymorning.zuhause.design.state

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.face

/**
 * The place kept for something that is still loading, such as a room's card before the home is read: the face of a
 * tile that is off, in [shape], breathing slowly, so that a page has its shape before its content comes and nothing
 * jumps when it does. It says nothing to a screen reader; the page says that it loads.
 */
@Composable
public fun Placeholder(modifier: Modifier = Modifier, shape: Shape = RoundedCornerShape(Radii.card)) {
    val breath by rememberInfiniteTransition(label = "placeholder").animateFloat(
        initialValue = 1f,
        targetValue = Motion.placeholderRest,
        animationSpec = infiniteRepeatable(tween(Motion.placeholderBreath), RepeatMode.Reverse),
        label = "breath",
    )
    Spacer(modifier.graphicsLayer { alpha = breath }.face(Zuhause.colours.surfaceOff, shape))
}
