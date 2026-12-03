package io.github.hazymorning.zuhause.room

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * White status bar icons while a room's picture lies under them ([isOnPicture]), whatever the theme, so the clock reads
 * on a dark picture; the theme's own icons again once the bar covers the picture or the room closes.
 */
@Composable
fun StatusBarOnPicture(isOnPicture: Boolean) {
    val window = LocalActivity.current?.window ?: return
    val view = LocalView.current
    val isLightTheme = !Zuhause.colours.isDark
    DisposableEffect(window, isOnPicture, isLightTheme) {
        val icons = WindowCompat.getInsetsController(window, view)
        icons.isAppearanceLightStatusBars = isLightTheme && !isOnPicture
        onDispose { icons.isAppearanceLightStatusBars = isLightTheme }
    }
}
