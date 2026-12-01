package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.Spacing

/**
 * Every button that is not the main action (components 2.2), measured like [MainButton]. Its fill is
 * `surface` on a backdrop and `surfaceField` in a sheet; with [fill] false it is text only, for
 * "Enter an address", "Skip" and "Cancel". [contentAlignment] places icon and text, centred unless a
 * sheet says otherwise.
 */
@Composable
public fun QuietButton(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    fill: Boolean = true,
    isLarge: Boolean = false,
    isEnabled: Boolean = true,
    isPending: Boolean = false,
    haptic: Haptic? = null,
    contentAlignment: Alignment.Horizontal = Alignment.CenterHorizontally,
) {
    val palette = AppTheme.palette
    val surface = if (LocalControlLevel.current == ControlLevel.Sheet) palette.surfaceField else palette.surface
    ButtonFrame(
        text = text,
        icon = icon,
        roles =
        ButtonRoles(
            fill = if (fill) surface else null,
            pressedFill = if (fill) palette.surfacePressed else null,
            content = palette.onSurface,
        ),
        onTap = onTap,
        isLarge = isLarge,
        isEnabled = isEnabled,
        isPending = isPending,
        haptic = haptic,
        sidePadding = if (fill) buttonSidePadding(isLarge) else Spacing.s3,
        contentAlignment = contentAlignment,
        modifier = modifier,
    )
}

/**
 * Where a control sits, which sets the fill of a quiet button or an icon button's disc: `surface` on
 * a backdrop and inside a `surfaceField` row, `surfaceField` on a sheet.
 */
internal enum class ControlLevel { Backdrop, Sheet }

internal val LocalControlLevel = compositionLocalOf { ControlLevel.Backdrop }
