package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The bar behind the status bar of a screen without a header, whose content scrolls under the clock and the icons. It
 * fades in once [isShown], when the content has left its top, in the colour of the screen headers.
 */
@Composable
public fun StatusBarScrim(isShown: Boolean, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shown by animateFloatAsState(if (isShown) 1f else 0f, Motion.fade(), label = "scrim")
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .graphicsLayer { alpha = shown }
            .background(colours.bar)
            .hairline(colours.divider, isTop = false)
            .windowInsetsTopHeight(WindowInsets.statusBars),
    )
}
