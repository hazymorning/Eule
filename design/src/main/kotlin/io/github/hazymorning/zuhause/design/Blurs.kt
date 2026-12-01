package io.github.hazymorning.zuhause.design

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** The soft layer of a backdrop image and the stored crop (foundations 8.2, 8.3). */
public object Blurs {
    /** The image is area-averaged to cells of this size before the blur. */
    public val softCell: Dp = 4.dp

    /** Gaussian standard deviation of the soft layer behind a room. */
    public val room: Dp = 30.dp

    /** Gaussian standard deviation of the soft layer behind Home, where the picture stays recognisable. */
    public val home: Dp = 22.dp

    /** Box-blur passes per axis that approximate the Gaussian. */
    public val boxPasses: Int = 3

    /** Saturation multiplier of the room soft layer, in linear light around Rec. 709 luminance. */
    public val roomSaturation: Float = 0.85f
    public val homeSaturation: Float = 0.95f

    /** Long side of the stored crop, in pixels. */
    public val storedLongSide: Int = 1440

    /** JPEG quality of the stored crop. */
    public val storedQuality: Int = 90

    /** Cell of the luminance bounds. */
    public val boundsCell: Dp = 8.dp
}
