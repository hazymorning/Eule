package io.github.hazymorning.zuhause.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object TouchTargets {
    /** Whatever operates a card, the room light or a sheet, and the main action. */
    public val main: Dp = 64.dp

    /** Every other control. */
    public val min: Dp = 48.dp
}
