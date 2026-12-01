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

    /** Behind every sheet. */
    public val sheet: Color
        @Composable @ReadOnlyComposable
        get() = perTheme(light = sheetLight, dark = sheetDark)

    internal val roomCardImageColour = Color(0xFF0C0A08)
    internal val roomCardImageStrength = 0.78f
    internal val roomCardImageWarningStrength = 0.86f

    /** Over the room card or tile image, top to bottom of the card; white-proof for `onImage` and `onImageMuted`. */
    public val roomCardImage: Brush = roomCardScrim(roomCardImageStrength)

    /** The same shape, drawn instead while the card shows `warningOnImage`. */
    public val roomCardImageWarning: Brush = roomCardScrim(roomCardImageWarningStrength)

    private val cameraStillColour = Color(0xFF0A0A0A)

    /** Over a camera card, top to bottom of the card: clear above the bottom 70 %. */
    public val cameraStill: Brush =
        Brush.verticalGradient(
            0f to cameraStillColour.copy(alpha = 0f),
            0.30f to cameraStillColour.copy(alpha = 0f),
            1f to cameraStillColour.copy(alpha = 0.72f),
        )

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

// Clear over the top 30 % of the card, then deepening to strength at the bottom (foundations 8.6).
internal fun roomCardScrim(strength: Float): Brush {
    fun stop(fraction: Float): Pair<Float, Color> {
        val alpha = roomCardScrimAlpha(strength = strength, fraction = fraction)
        return fraction to Scrims.roomCardImageColour.copy(alpha = alpha)
    }

    return Brush.verticalGradient(
        stop(fraction = 0f),
        stop(fraction = ROOM_CARD_SCRIM_CLEAR),
        stop(fraction = ROOM_CARD_SCRIM_MIDDLE),
        stop(fraction = 1f),
    )
}

/** The alpha of the room card scrim of [strength] at [fraction] of the card height. */
internal fun roomCardScrimAlpha(strength: Float, fraction: Float): Float {
    val middle = strength * ROOM_CARD_SCRIM_MIDDLE_SHARE
    return when {
        fraction <= ROOM_CARD_SCRIM_CLEAR -> 0f
        fraction <= ROOM_CARD_SCRIM_MIDDLE -> middle * (fraction - ROOM_CARD_SCRIM_CLEAR) / ROOM_CARD_SCRIM_RISE
        else -> middle + (strength - middle) * (fraction - ROOM_CARD_SCRIM_MIDDLE) / (1 - ROOM_CARD_SCRIM_MIDDLE)
    }
}

private const val ROOM_CARD_SCRIM_CLEAR = 0.30f
private const val ROOM_CARD_SCRIM_MIDDLE = 0.62f
private const val ROOM_CARD_SCRIM_RISE = ROOM_CARD_SCRIM_MIDDLE - ROOM_CARD_SCRIM_CLEAR

// The middle stop is 0.62 at strength 0.78; the shape scales with the strength.
private const val ROOM_CARD_SCRIM_MIDDLE_SHARE = 0.62f / 0.78f
