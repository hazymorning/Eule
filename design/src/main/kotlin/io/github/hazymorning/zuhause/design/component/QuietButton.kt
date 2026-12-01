package io.github.hazymorning.zuhause.design.component

import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalView
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Haptic
import io.github.hazymorning.zuhause.design.Spacing

/**
 * Every button that is not the main action (components 2.2), measured like [MainButton]. Its fill is
 * `surface` on a backdrop, `surfaceField` in a sheet and `surfaceSheet` inside a `surfaceField` row;
 * while a details sheet is not connected `surfaceDisabled`, and a tap is refused (components 8.4).
 * With [fill] false it is text only, for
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
    val view = LocalView.current
    val refusal = LocalNotConnected.current
    val surface =
        when {
            refusal != null -> palette.surfaceDisabled
            LocalControlLevel.current == ControlLevel.Sheet -> palette.surfaceField
            LocalControlLevel.current == ControlLevel.Field -> palette.surfaceSheet
            else -> palette.surface
        }
    ButtonFrame(
        text = text,
        icon = icon,
        roles =
        ButtonRoles(
            fill = if (fill) surface else null,
            pressedFill = if (fill && refusal == null) palette.surfacePressed else null,
            content = palette.onSurface,
        ),
        onTap = refusal?.let { message -> { message.refuse(view) } } ?: onTap,
        isLarge = isLarge,
        isEnabled = isEnabled,
        isPending = isPending,
        haptic = haptic.takeIf { refusal == null },
        sidePadding = if (fill) buttonSidePadding(isLarge) else Spacing.s3,
        contentAlignment = contentAlignment,
        modifier = modifier,
    )
}

/**
 * Where a control sits, which sets the fill of a quiet button or an icon button's disc: `surface` on
 * a backdrop, `surfaceField` on a sheet, `surfaceSheet` inside a `surfaceField` row ([Field]).
 */
internal enum class ControlLevel { Backdrop, Sheet, Field }

internal val LocalControlLevel = compositionLocalOf { ControlLevel.Backdrop }
