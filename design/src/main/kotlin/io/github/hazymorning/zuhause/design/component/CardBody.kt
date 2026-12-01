package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A card's surface (components 3.2, 3.3): its shape, fill and press, [drawAmount] over the fill (a
 * brightness fill, a cover band), the error or unavailable outline, and [drawOver] above the
 * content (the hold track). It is one TalkBack node described by [semantics], or in edit mode by
 * its [edit] actions, and it takes the edit appearance of [edit]; null where it is no card (the
 * room-light bar).
 */
@Composable
internal fun CardBody(
    size: CardSize,
    colours: CardColours,
    condition: CardCondition,
    interactionSource: InteractionSource,
    semantics: SemanticsPropertyReceiver.() -> Unit,
    modifier: Modifier = Modifier,
    edit: CardEdit? = null,
    drawAmount: DrawScope.() -> Unit = {},
    drawOver: DrawScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit,
) {
    val pressed = rememberPressFraction(interactionSource)
    val errorAlpha by animateFloatAsState(
        targetValue = if (condition.isError) 1f else 0f,
        animationSpec = Motion.stateChange(),
        label = "error",
    )
    val outline = AppTheme.palette.outline
    val shownSemantics = if (edit != null && edit.isEditing) editSemantics(edit) else semantics
    val surface =
        Modifier.drawBehind {
            drawRect(lerp(start = colours.fill, stop = colours.pressedFill, fraction = pressed()))
            drawAmount()
        }
    Box(
        modifier
            .then(if (edit == null) Modifier else Modifier.cardEditAppearance(edit, colours))
            .fillMaxWidth()
            .heightIn(min = cardMinHeight(size))
            .touchTargetOutline()
            .semantics(mergeDescendants = true, properties = shownSemantics)
            .clip(RoundedCornerShape(Radii.card))
            .then(surface)
            .drawWithContent {
                drawContent()
                if (condition.isUnavailable) {
                    drawOutline(colour = outline, stroke = Strokes.unavailable, radius = Radii.card)
                }
                if (errorAlpha > 0f) {
                    drawOutline(
                        colour = colours.warning.copy(alpha = errorAlpha),
                        width = Strokes.error,
                        radius = Radii.card,
                    )
                }
                drawOver()
            },
    ) {
        Box(Modifier.fillMaxWidth().clearAndSetSemantics {}, content = content)
    }
}

/**
 * The common arrangement inside a card (components 3.2): [top] at the top, the text block at the
 * bottom, at least `Spacing.cardInnerGap` apart.
 */
@Composable
internal fun CardColumn(size: CardSize, top: @Composable () -> Unit, text: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .heightIn(min = cardMinHeight(size))
            .padding(cardPadding(size)),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        top()
        Column(Modifier.padding(top = Spacing.cardInnerGap), content = text)
    }
}

/**
 * The size a card is drawn at: from `TextStyles.scaleOneColumn` every grid has one column and a
 * small card is drawn wide (components 3.2).
 */
@Composable
internal fun drawnSize(size: CardSize): CardSize =
    if (size == CardSize.Small && TextStyles.fontScale >= TextStyles.scaleOneColumn) CardSize.Wide else size

@Composable
internal fun mainIconSize(size: CardSize): Dp =
    scaledIconSize(
        when (size) {
            CardSize.Small -> IconSizes.card
            CardSize.Wide -> IconSizes.wide
            CardSize.Large -> IconSizes.large
        },
    )

internal fun cardPadding(size: CardSize): Dp =
    if (size == CardSize.Large) Spacing.cardPaddingLarge else Spacing.cardPadding

internal fun cardMinHeight(size: CardSize): Dp =
    if (size == CardSize.Large) Sizes.cardHeightLarge else Sizes.cardHeightSmall
