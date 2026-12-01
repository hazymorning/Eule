package io.github.hazymorning.zuhause.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Blurs {
    /** Gaussian standard deviation of the soft layer behind a room. */
    public val room: Dp = 30.dp

    /** Gaussian standard deviation of the soft layer behind Home. */
    public val home: Dp = 22.dp
    public val roomSaturation: Float = 0.85f
    public val homeSaturation: Float = 0.95f

    /** The soft layer is computed at this fraction of the screen size, its deviation scaled alike. */
    public val workScale: Float = 0.25f

    /** The image is extended by this much on every side, edge pixels repeated, before the blur. */
    public val bleed: Dp = 60.dp
}
