package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.compositeOver
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic

/**
 * The one accent button of a screen or sheet, its main action (components 2.1). It is 48 dp high, or
 * 64 dp when [isLarge]; its width is its content's unless [modifier] says otherwise. While
 * [isPending] (it started something that takes time) a ring replaces [icon] and it cannot be tapped
 * again; while not [isEnabled] it is dimmed. [haptic] plays on a tap, where the interaction has one.
 */
@Composable
public fun MainButton(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    isLarge: Boolean = false,
    isEnabled: Boolean = true,
    isPending: Boolean = false,
    haptic: Haptic? = null,
) {
    val palette = AppTheme.palette
    ButtonFrame(
        text = text,
        icon = icon,
        roles =
        ButtonRoles(
            fill = palette.action,
            pressedFill = palette.onAction.copy(alpha = Alphas.pressedOverlay).compositeOver(palette.action),
            content = palette.onAction,
        ),
        onTap = onTap,
        isLarge = isLarge,
        isEnabled = isEnabled,
        isPending = isPending,
        haptic = haptic,
        sidePadding = buttonSidePadding(isLarge),
        contentAlignment = Alignment.CenterHorizontally,
        modifier = modifier,
    )
}
