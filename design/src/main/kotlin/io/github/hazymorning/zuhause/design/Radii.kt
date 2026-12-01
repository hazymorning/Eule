package io.github.hazymorning.zuhause.design

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Radii {
    public val card: Dp = 20.dp
    public val roomCard: Dp = 28.dp
    public val roomTile: Dp = 24.dp
    public val sheet: Dp = 28.dp
    public val slab: Dp = 24.dp
    public val field: Dp = 16.dp
    public val artSmall: Dp = 12.dp
    public val artLarge: Dp = 16.dp
    public val artSheet: Dp = 18.dp
    public val silhouette: Dp = 4.dp

    /** Half the shorter side: a pill or a disc. */
    public val full: CornerSize = CornerSize(percent = 50)
}
