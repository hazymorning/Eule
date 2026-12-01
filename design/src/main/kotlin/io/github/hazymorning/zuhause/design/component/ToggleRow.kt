package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import io.github.hazymorning.zuhause.design.TextStyles

/**
 * A row that switches something on and off (components 8.10), in the lit language instead of a
 * switch: `surfaceField` off, `lit` on. [icon] defaults to the pin (`icon_pin` on, `icon_unpin` off);
 * an included light passes its own. An [isUnavailable] row keeps only the dashed outline and
 * cannot be tapped; while the sheet is not connected it is drawn in the disabled roles and a tap is
 * refused (components 8.4). TalkBack reads it as a switch.
 */
@Composable
internal fun ToggleRow(
    name: String,
    subLine: String?,
    isOn: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    isUnavailable: Boolean = false,
) {
    val palette = AppTheme.palette
    val interactionSource = rememberInteractionSource()
    val refusal = LocalNotConnected.current
    val isLit = isOn && !isUnavailable
    val roles = slabRoles(isLit = isLit, isDisabled = refusal != null && !isUnavailable)
    val muted = if (isLit) roles.content else palette.onSurfaceMuted
    val iconColour = if (isUnavailable) palette.onSurfaceMuted else roles.icon
    val surface =
        Modifier.rowSurface(
            roles = roles,
            isLit = isLit,
            isUnavailable = isUnavailable,
            isPressable = refusal == null,
            interactionSource = interactionSource,
        )
    val toggle =
        Modifier.rowToggle(
            isOn = isOn,
            isUnavailable = isUnavailable,
            refusal = refusal,
            onToggle = onToggle,
            interactionSource = interactionSource,
        )
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.buttonHeightLarge)
            .touchTargetOutline()
            .then(surface)
            .litHairline(isShown = isLit, radius = Radii.card)
            .then(toggle)
            .padding(Spacing.s4),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            icon = icon ?: pinIcon(isOn),
            size = scaledIconSize(IconSizes.card),
            colour = iconColour,
            description = null,
        )
        Column(Modifier.weight(1f)) {
            AppText(text = name, style = TextStyles.strong, colour = roles.content, maxLines = 2)
            if (subLine != null) AppText(text = subLine, style = TextStyles.support, colour = muted, maxLines = 2)
        }
    }
}

// A tap toggles with its haptic, or is refused while the sheet is not connected.
@Composable
private fun Modifier.rowToggle(
    isOn: Boolean,
    isUnavailable: Boolean,
    refusal: CardMessage?,
    onToggle: () -> Unit,
    interactionSource: MutableInteractionSource,
): Modifier {
    val view = LocalView.current
    return toggleable(
        value = isOn,
        interactionSource = interactionSource,
        indication = LocalIndication.current,
        enabled = !isUnavailable,
        role = Role.Switch,
        onValueChange = { turnsOn ->
            if (refusal != null) {
                refusal.refuse(view)
            } else {
                (if (turnsOn) Haptics.toggleOn else Haptics.toggleOff).play(view)
                onToggle()
            }
        },
    )
}

// The row's surface: its fill, pressed in the press's fraction, or only the dashed outline when unavailable.
@Composable
private fun Modifier.rowSurface(
    roles: SlabRoles,
    isLit: Boolean,
    isUnavailable: Boolean,
    isPressable: Boolean,
    interactionSource: InteractionSource,
): Modifier {
    val palette = AppTheme.palette
    val pressed = rememberPressFraction(interactionSource)
    val pressedFill =
        when {
            !isPressable -> roles.surface
            isLit -> palette.litPressed
            else -> palette.surfacePressed
        }
    return if (isUnavailable) {
        drawBehind { drawOutline(colour = palette.outline, stroke = Strokes.unavailable, radius = Radii.card) }
    } else {
        surfaceFill(RoundedCornerShape(Radii.card)) {
            lerp(start = roles.surface, stop = pressedFill, fraction = pressed())
        }
    }
}

// The pin toggle's own icon: pinned or not.
private fun pinIcon(isPinned: Boolean): Int = if (isPinned) R.drawable.icon_pin else R.drawable.icon_unpin
