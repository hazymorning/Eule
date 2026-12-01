package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * An icon in a 48 dp target (components 2.3): back, close, Undo. With [hasDisc], a 48 dp disc behind
 * it, `surface` on a backdrop and `surfaceField` in a sheet. [description] names it for TalkBack.
 */
@Composable
public fun IconButton(
    @DrawableRes icon: Int,
    description: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    hasDisc: Boolean = false,
    isEnabled: Boolean = true,
    haptic: Haptic? = null,
) {
    val palette = AppTheme.palette
    val disc = if (LocalControlLevel.current == ControlLevel.Sheet) palette.surfaceField else palette.surface
    IconButtonFrame(
        icon = icon,
        iconSize = scaledIconSize(IconSizes.card),
        colour = palette.onSurface,
        disc = if (hasDisc) disc else null,
        description = description,
        onTap = onTap,
        isEnabled = isEnabled,
        haptic = haptic,
        modifier = modifier,
    )
}

/** The frame of an icon button, also the clear button inside a field: `icon_close` 20 in muted, no disc. */
@Composable
internal fun IconButtonFrame(
    @DrawableRes icon: Int,
    iconSize: Dp,
    colour: Color,
    disc: Color?,
    description: String,
    onTap: () -> Unit,
    isEnabled: Boolean,
    haptic: Haptic?,
    modifier: Modifier = Modifier,
) {
    val view = LocalView.current
    val pressedDisc = AppTheme.palette.surfacePressed
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val alpha = if (isEnabled) 1f else Alphas.disabledControl
    Box(
        modifier
            .size(TouchTargets.min)
            .touchTargetOutline()
            .semantics { contentDescription = description }
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = isEnabled,
                role = Role.Button,
                onClick = {
                    haptic?.play(view)
                    onTap()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (disc != null) {
            Box(
                Modifier
                    .size(Sizes.backDisc)
                    .drawBehind {
                        drawCircle(
                            lerp(start = disc, stop = pressedDisc, fraction = pressed()).copy(alpha = alpha),
                        )
                    },
            )
        }
        Icon(icon = icon, size = iconSize, colour = colour.copy(alpha = colour.alpha * alpha), description = null)
    }
}
