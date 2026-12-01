package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.util.lerp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * The disc at a card's top-right corner that opens its details sheet (components 2.5). [colour] is
 * `onSurface` or, on a lit card, `onLit`. It is no node of its own for TalkBack: the card offers
 * "Details". Moves pass through to the card, so a sideways drag from it still sets the brightness.
 */
@Composable
internal fun DetailsHandle(
    onTap: () -> Unit,
    onEdit: (() -> Unit)?,
    colour: () -> Color,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val interactionSource = remember { MutableInteractionSource() }
    val pressed = rememberPressFraction(interactionSource)
    Box(
        modifier
            .size(TouchTargets.min)
            .touchTargetOutline()
            .clearAndSetSemantics {}
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onLongClick =
                onEdit?.let { enterEdit ->
                    {
                        Haptics.editStart.play(view)
                        enterEdit()
                    }
                },
                hapticFeedbackEnabled = false,
                onClick = onTap,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(Sizes.handleDisc)
                .drawBehind {
                    val alpha = lerp(start = Alphas.handle, stop = Alphas.handlePressed, fraction = pressed())
                    drawCircle(colour().copy(alpha = alpha))
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon = R.drawable.icon_details,
                size = scaledIconSize(IconSizes.inline),
                colour = colour(),
                description = null,
            )
        }
    }
}
