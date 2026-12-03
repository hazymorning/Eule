package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.docked

/**
 * What stays at the bottom edge of the screens that show the home, as one block: the docked player over the bottom
 * navigation. The block stands off what scrolls under it by one soft shadow, which its top edge casts upwards: the
 * player's while it shows, the navigation's otherwise. Its parts come and go as [DockPart]s, which grow out of the
 * block and sink back into it, so that the edge and its shadow move with them.
 */
@Composable
public fun Dock(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(modifier = modifier.fillMaxWidth().docked(), content = content)
}

/**
 * A part of the [Dock] while [isShown]: it grows up out of the block and sinks back down into it, cut off at the
 * block's edge. It does not fade, as the shadow under the block would show through it.
 */
@Composable
public fun DockPart(isShown: Boolean, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    AnimatedVisibility(
        visible = isShown,
        modifier = modifier,
        enter = expandVertically(Motion.state(), expandFrom = Alignment.Top),
        exit = shrinkVertically(Motion.state(), shrinkTowards = Alignment.Top),
    ) {
        content()
    }
}
