package io.github.hazymorning.zuhause.design.edit

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The floating shadow under a card that is being moved, in the card's [shape]: it fades in while [isLifted] and out
 * once the card is set down. The card keeps its size.
 */
@Composable
public fun Modifier.lifted(isLifted: Boolean, shape: Shape): Modifier {
    val lift by animateFloatAsState(if (isLifted) 1f else 0f, Motion.fade(), label = "lift")
    if (lift == 0f) return this
    val shadow =
        Shadow(
            radius = Spacing.xxl,
            color = Zuhause.colours.shadow.copy(alpha = if (Zuhause.colours.isDark) 0.5f else 0.14f),
            offset = DpOffset(x = 0.dp, y = Spacing.s),
            alpha = lift,
        )
    return dropShadow(shape = shape, shadow = shadow)
}
