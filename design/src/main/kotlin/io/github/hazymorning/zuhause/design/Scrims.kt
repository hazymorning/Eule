package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Scrims {
    internal val sheetLight = Color(0xFF181410).copy(alpha = 0.36f)
    internal val sheetDark = Color(0xFF000000).copy(alpha = 0.55f)

    /** Alpha of `backdropTop` over the top of a room's soft layer. */
    public val roomToneTop: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = 0.76f, dark = 0.80f)

    /** Alpha of `backdropBottom` over the bottom of a room's soft layer, linear in between. */
    public val roomToneBottom: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = 0.82f, dark = 0.82f)

    public val homeToneTop: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = 0.60f, dark = 0.62f)

    public val homeToneBottom: Float
        @Composable @ReadOnlyComposable
        get() = perTheme(light = 0.70f, dark = 0.70f)

    /** Behind every sheet. */
    public val sheet: Color
        @Composable @ReadOnlyComposable
        get() = perTheme(light = sheetLight, dark = sheetDark)

    private val roomCardImageColour = Color(0xFF0C0A08)

    /** Over the room card image, top to bottom of the card. */
    public val roomCardImage: Brush =
        Brush.verticalGradient(
            0f to roomCardImageColour.copy(alpha = 0f),
            0.30f to roomCardImageColour.copy(alpha = 0f),
            0.62f to roomCardImageColour.copy(alpha = 0.62f),
            1f to roomCardImageColour.copy(alpha = 0.78f),
        )

    private val cameraStillColour = Color(0xFF0A0A0A)

    /** Over a camera card, top to bottom of the card: clear above the bottom 70 %. */
    public val cameraStill: Brush =
        Brush.verticalGradient(
            0f to cameraStillColour.copy(alpha = 0f),
            0.30f to cameraStillColour.copy(alpha = 0f),
            1f to cameraStillColour.copy(alpha = 0.72f),
        )

    /** Only over a sharp image at the top of a room, so the status bar stays readable. */
    public val systemBar: ScrimFade = ScrimFade(colour = Color(0xFF000000).copy(alpha = 0.34f), length = 72.dp)

    /** Height of the sharp image region at the top of a room. */
    public val roomTopHeight: Dp = 360.dp

    /** The sharp image is fully visible down to this fraction of the region, then fades to 0 at its end. */
    public val roomTopMaskStart: Float = 0.42f

    /** A `backdropTop` tone at [roomToneTop] fades in over the sharp image from this fraction of the region. */
    public val roomTopToneStart: Float = 0.28f

    /** The tone of [roomTopToneStart] is full from this fraction of the region on. */
    public val roomTopToneEnd: Float = 0.62f
    public val cropOutside: Color = Color(0xFF000000).copy(alpha = 0.55f)
}
