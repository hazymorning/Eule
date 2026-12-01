package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.IconSizes
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.TouchTargets

/**
 * A link (components 2.4): "All rooms ›", "New room", "Undo". Text in `section`, followed by a
 * chevron, or after a [leadingIcon] ("New room", "Undo") with no chevron. Its target is at least
 * 48 dp high and reaches `Spacing.s3` further on its start side, away from the screen edge it sits at.
 * [haptic] plays on a tap where the interaction has one (Undo).
 */
@Composable
public fun TextLink(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes leadingIcon: Int? = null,
    haptic: Haptic? = null,
) {
    val view = LocalView.current
    val palette = AppTheme.palette
    val interactionSource = rememberInteractionSource()
    val pressed = rememberPressFraction(interactionSource)
    val colour = { lerp(start = palette.onSurface, stop = palette.onSurfaceMuted, fraction = pressed()) }
    val iconSize = stateLineIconSize(IconSizes.inline)
    val tap =
        Modifier.clickable(
            interactionSource = interactionSource,
            indication = LocalIndication.current,
            role = Role.Button,
            onClick = {
                haptic?.play(view)
                onTap()
            },
        )
    Row(
        modifier
            .heightIn(min = TouchTargets.min)
            .touchTargetOutline()
            .then(tap)
            .padding(start = Spacing.s3),
        horizontalArrangement = if (leadingIcon == null) Arrangement.Start else Arrangement.spacedBy(Spacing.inlineGap),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leadingIcon != null) Icon(icon = leadingIcon, size = iconSize, colour = colour(), description = null)
        AppText(text = text, style = TextStyles.section, colour = colour, maxLines = 2)
        if (leadingIcon == null) {
            Icon(icon = R.drawable.icon_chevron, size = iconSize, colour = colour(), description = null)
        }
    }
}
