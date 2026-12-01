package io.github.hazymorning.zuhause.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

public object Scrims {
    internal val sheetLight = Color(0xFF181410).copy(alpha = 0.36f)
    internal val sheetDark = Color(0xFF000000).copy(alpha = 0.55f)

    /** Behind every sheet. */
    public val sheet: Color
        @Composable @ReadOnlyComposable
        get() = perTheme(light = sheetLight, dark = sheetDark)

    /**
     * Over the room card or tile image, anchored to the top of its text block (name and meta);
     * white-proof for `onImage` and `onImageMuted`.
     */
    public val roomCardImage: TextScrim = TextScrim(colour = Color(0xFF0C0A08), alpha = 0.78f, ramp = 24.dp)

    /** Drawn instead of [roomCardImage] while the card or tile shows `warningOnImage`. */
    public val roomCardImageWarning: TextScrim = TextScrim(colour = Color(0xFF0C0A08), alpha = 0.86f, ramp = 24.dp)

    /**
     * Over a camera card's still, anchored to the top of its text block (name and state line);
     * white-proof for `onImage` and `onImageMuted`.
     */
    public val cameraStill: TextScrim = TextScrim(colour = Color(0xFF0A0A0A), alpha = 0.72f, ramp = 24.dp)

    /**
     * Only over a sharp image at the top of a room, where the status-bar icons are light: it holds
     * `Contrast.nonText` for them against pure white.
     */
    public val systemBar: ScrimFade = ScrimFade(colour = Color(0xFF000000).copy(alpha = 0.43f), length = 40.dp)

    /** Height of the sharp image region at the top of a room. */
    public val roomTopHeight: Dp = 360.dp

    /** The sharp image is fully visible down to this fraction of the region, then fades to 0 at its end. */
    public val roomTopMaskStart: Float = 0.42f

    /** The veil behind the travelling name when it is drawn in `FixedColours.onImage`. */
    public val nameVeilDark: Color = Color(0xFF0C0A08)

    /** The upper bound of the name veil's alpha, proven against pure white and pure black in light and dark. */
    public val nameVeilMax: Float = 0.45f

    /** The other polarity must need at least this much less veil before the name switches. */
    public val nameVeilHysteresis: Float = 0.05f

    /** Vertical feathering of the veil rect. */
    public val nameVeilFeather: Dp = 16.dp

    /** The name's text zone is its line box plus this on every side. */
    public val nameVeilPadding: Dp = 4.dp
    public val cropOutside: Color = Color(0xFF000000).copy(alpha = 0.55f)

    /** The alpha the room transition's scrim reaches at progress 0.5. */
    public val roomTransitionAlpha: Float = 0.72f

    /**
     * The scrim over the scene beneath a room at the room transition's [progress]: the room
     * palette's [backdropTop], reaching [roomTransitionAlpha] at progress 0.5 (foundations 12.4.3).
     */
    public fun roomTransition(backdropTop: Color, progress: Float): Color =
        backdropTop.copy(alpha = roomTransitionAlpha * roomTransitionRamp.valueAt(progress))
}

private val roomTransitionRamp = ProgressRamp(start = 0f, end = 0.5f, easing = Easings.linear)
