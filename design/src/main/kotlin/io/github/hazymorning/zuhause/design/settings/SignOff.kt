package io.github.hazymorning.zuhause.design.settings

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.shadow.Shadow
import io.github.hazymorning.zuhause.design.state.BrandMark
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What Settings ends on, as a book ends on its colophon: the app's mark, large and faint in the brand's colour, the
 * ground of the app's [name] set over it in place of the dot at rest in its middle. It comes once [isShown], softly:
 * the mark fades in as it turns into its place, and the name, a step behind it, rises a little into the dot's place as
 * it fades in. Where it is shown from the start, it is simply there.
 */
@Composable
public fun SignOff(name: String, isShown: Boolean, modifier: Modifier = Modifier) {
    val coming = updateTransition(targetState = isShown, label = "signOff")
    val mark = coming.animateFloat(transitionSpec = { Motion.signOffMark() }, label = "mark") { if (it) 1f else 0f }
    val word = coming.animateFloat(transitionSpec = { Motion.signOffName() }, label = "name") { if (it) 1f else 0f }
    val colours = Zuhause.colours
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        BrandMark(
            size = Sizes.signOffMark,
            modifier =
            Modifier.graphicsLayer {
                // One drawing, so its faintness can go on it alone, without a layer of its own.
                compositingStrategy = CompositingStrategy.ModulateAlpha
                alpha = Alphas.signOffMark * mark.value
                rotationZ = (mark.value - 1f) * Motion.signOffTurn
            },
        )
        // The name takes the place of the mark's dot: it clears a soft room for itself in the page's tone, where the
        // dot would show between its letters.
        Text(
            text = name,
            style = Zuhause.type.display,
            colour = colours.textSecondary,
            modifier =
            Modifier
                .graphicsLayer {
                    alpha = word.value
                    translationY = (1f - word.value) * Spacing.s.toPx()
                }.dropShadow(CircleShape, Shadow(radius = Spacing.s, color = colours.bg))
                .padding(vertical = Spacing.s),
        )
    }
}
