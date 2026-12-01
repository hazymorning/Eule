package io.github.hazymorning.zuhause.design.component

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R

/**
 * The mark beside an error (components 1.5), in `warning`, `warningOnLit` on lit surfaces or
 * `onWarningSurface` on warning surfaces. The error text says what it means, so it has no description.
 */
@Composable
public fun WarningMark(size: Dp, colour: Color, modifier: Modifier = Modifier) {
    Icon(icon = R.drawable.icon_warning, size = size, colour = colour, description = null, modifier = modifier)
}
