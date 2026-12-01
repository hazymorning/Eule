package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A colour to choose (components 8.3): a 52 dp disc in [colour] with a faint inner edge, [name] under
 * it, and the selection ring when [isSelected]. It plays `Haptics.choose`; TalkBack reads it as a
 * radio button.
 */
@Composable
internal fun Swatch(
    colour: Color,
    name: String,
    isSelected: Boolean,
    onChoose: () -> Unit,
    modifier: Modifier = Modifier,
    isEnabled: Boolean = true,
) {
    val palette = AppTheme.palette
    ChoiceColumn(
        name = name,
        isSelected = isSelected,
        onChoose = onChoose,
        isEnabled = isEnabled,
        modifier = modifier,
    ) {
        val ring =
            Modifier.selectionRing(
                isSelected = isSelected,
                colour = palette.selection,
                gap = palette.surfaceSheet,
                radius = null,
            )
        val disc =
            Modifier.drawBehind {
                drawCircle(colour)
                val edge = Strokes.imageRing.toPx()
                drawCircle(
                    color = FixedColours.swatchEdge,
                    radius = size.minDimension / 2 - edge / 2,
                    style = Stroke(edge),
                )
            }
        Box(
            Modifier
                .size(Sizes.swatch)
                .then(ring)
                .then(disc),
        )
    }
}

/**
 * A choice of a disc over its name, at least [width] wide (wider where the name's longest word needs
 * it) and at least [minHeight] high: the swatch, the icon choice and the backdrop tile share it.
 */
@Composable
internal fun ChoiceColumn(
    name: String?,
    isSelected: Boolean,
    onChoose: () -> Unit,
    isEnabled: Boolean,
    modifier: Modifier = Modifier,
    width: Dp = Sizes.swatchColumn,
    nameLines: Int = 1,
    minHeight: Dp = Sizes.swatchColumn + Spacing.s5,
    description: String? = null,
    content: @Composable () -> Unit,
) {
    val palette = AppTheme.palette
    val view = LocalView.current
    val refusal = LocalNotConnected.current
    val interactionSource = rememberInteractionSource()
    val alpha = if (isEnabled) 1f else Alphas.disabledControl
    val select =
        Modifier.selectable(
            selected = isSelected,
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            enabled = isEnabled,
            role = Role.RadioButton,
            onClick = {
                if (refusal != null) {
                    refusal.refuse(view)
                } else {
                    Haptics.choose.play(view)
                    onChoose()
                }
            },
        )
    Column(
        modifier
            .widthIn(min = width)
            .width(IntrinsicSize.Min)
            .heightIn(min = minHeight)
            .touchTargetOutline()
            .then(select)
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description }),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        Box(Modifier.alpha(alpha)) { content() }
        if (name != null) {
            // Not connected, every name is muted; the disc and the ring stay, they are the lamp's colour.
            val colour = if (isSelected && refusal == null) palette.onSurface else palette.onSurfaceMuted
            AppText(
                text = name,
                style = TextStyles.small.copy(textAlign = TextAlign.Center),
                colour = colour.copy(alpha = colour.alpha * alpha),
                maxLines = nameLines,
            )
        }
    }
}
