package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.Radii

/**
 * A tile to choose or step with (components 8.4): `surfaceField`, or `lit` when [isLit]; pressed
 * `surfacePressed` or `litPressed` with the press scale, a hairline inside when lit; dimmed when it
 * cannot act ([isEnabled] false); in the disabled roles while the sheet is not connected. With
 * [isSelected] non-null it is one of a set (a radio button for TalkBack), else an action.
 * It plays `Haptics.choose`.
 */
@Composable
internal fun ChoiceTile(
    isLit: Boolean,
    onTap: () -> Unit,
    height: Dp,
    modifier: Modifier = Modifier,
    isSelected: Boolean? = null,
    isEnabled: Boolean = true,
    description: String? = null,
    content: @Composable (ChoiceContent) -> Unit,
) {
    val palette = AppTheme.palette
    val view = LocalView.current
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val alpha = if (isEnabled) 1f else Alphas.disabledControl
    val refusal = LocalNotConnected.current
    val roles = slabRoles(isLit = isLit, isDisabled = refusal != null)
    val fill = roles.surface
    val pressedFill =
        when {
            refusal != null -> fill
            isLit -> palette.litPressed
            else -> palette.surfacePressed
        }
    val shape = RoundedCornerShape(Radii.card)
    val tap = {
        if (refusal != null) {
            refusal.refuse(view)
        } else {
            Haptics.choose.play(view)
            onTap()
        }
    }
    val input =
        if (isSelected == null) {
            Modifier.clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = isEnabled,
                role = Role.Button,
                onClick = tap,
            )
        } else {
            Modifier.selectable(
                selected = isSelected,
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = isEnabled,
                role = Role.RadioButton,
                onClick = tap,
            )
        }
    val surface =
        Modifier.drawBehind {
            val shown = lerp(start = fill, stop = pressedFill, fraction = pressed())
            drawOutline(
                outline = shape.createOutline(size = size, layoutDirection = layoutDirection, density = this),
                color = shown.copy(alpha = alpha),
            )
        }
    Box(
        modifier
            .heightIn(min = height)
            .touchTargetOutline()
            .then(surface)
            .litHairline(isShown = isLit, radius = Radii.card)
            .then(input)
            .then(if (description == null) Modifier else Modifier.semantics { contentDescription = description }),
        contentAlignment = Alignment.Center,
    ) {
        content(ChoiceContent(text = roles.content.copy(alpha = alpha), icon = roles.icon.copy(alpha = alpha)))
    }
}
