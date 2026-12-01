package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * The arrangement most cards share (components 3.2): the main icon (or image) and the aside value
 * in the top row, the name and the state line at the bottom, and at the corner the details handle
 * when [onOpenDetails] is given, or the warning mark in an error without an aside. [valueLine] is a
 * numeral between the name and the state line (a large climate card's target); [art] replaces
 * the main icon on a large media card, and on a wide one from `TextStyles.scaleOneColumn`.
 */
@Composable
internal fun ControlCard(
    name: String,
    @DrawableRes icon: Int,
    size: CardSize,
    colours: CardColours,
    condition: CardCondition,
    line: StateLine,
    interactionSource: InteractionSource,
    semantics: SemanticsPropertyReceiver.() -> Unit,
    onEdit: (() -> Unit)?,
    edit: CardEdit,
    modifier: Modifier = Modifier,
    image: ImageBitmap? = null,
    aside: String? = null,
    valueLine: String? = null,
    art: ImageBitmap? = null,
    onOpenDetails: (() -> Unit)? = null,
    drawAmount: DrawScope.() -> Unit = {},
    drawOver: DrawScope.() -> Unit = {},
) {
    val showsWarningMark = condition.isError && aside == null
    val clearsCorner = clearsCorner(hasHandle = onOpenDetails != null, edit = edit, showsWarningMark = showsWarningMark)
    CardBody(
        size = size,
        colours = colours,
        condition = condition,
        interactionSource = interactionSource,
        semantics = semantics,
        edit = edit,
        modifier = modifier,
        drawAmount = drawAmount,
        drawOver = drawOver,
    ) {
        CardColumn(
            size = size,
            top = {
                CardTopRow(size = size, aside = aside, colours = colours, clearsCorner = clearsCorner) {
                    if (art != null) {
                        CardArt(art = art, size = artSize(size), isUnavailable = condition.isUnavailable)
                    } else {
                        CardIcon(
                            icon = icon,
                            image = image,
                            size = size,
                            colours = colours,
                            isUnavailable = condition.isUnavailable,
                        )
                    }
                }
            },
        ) {
            CardName(name = name, size = size, colours = colours)
            if (valueLine != null) {
                AppText(text = valueLine, style = TextStyles.numeralM, colour = { colours.name }, maxLines = 1)
            }
            CardStateLine(line = line, colours = colours)
        }
        CardCorner(
            colours = colours,
            showsHandle = onOpenDetails != null && condition.isOperable && !condition.isError && !edit.isEditing,
            showsWarningMark = showsWarningMark,
            onOpenDetails = onOpenDetails ?: {},
            onEdit = onEdit,
        )
    }
}

// Media art in the top row: large on a large card, else small.
private fun artSize(size: CardSize): Dp = if (size == CardSize.Large) Sizes.artLarge else Sizes.artSmall

// The aside keeps clear of the handle's target, the hidden mark and the warning mark (components 3.2).
private fun clearsCorner(hasHandle: Boolean, edit: CardEdit, showsWarningMark: Boolean): Boolean {
    val showsHiddenMark = edit.isEditing && edit.isHidden
    return hasHandle || showsHiddenMark || showsWarningMark
}
