package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.roundToInt

/**
 * The darkest and brightest value of each channel in a zone, as opaque colours. Every colour in the
 * zone lies between them channel by channel, so its luminance lies between theirs.
 */
@Immutable
public class ChannelBounds internal constructor(internal val darkest: Int, internal val brightest: Int) {
    internal val luminanceRange: ClosedFloatingPointRange<Float>
        get() = luminance(darkest).toFloat()..luminance(brightest).toFloat()

    /** The bounds after [layer], with its alpha, is drawn over the zone. */
    public fun under(layer: Color): ChannelBounds =
        ChannelBounds(
            darkest = over(layer = layer, background = darkest),
            brightest = over(layer = layer, background = brightest),
        )
}

/**
 * The smallest alpha of [veil] over [zone] at which [text] holds `Contrast.nonText` on every pixel,
 * as the travelling name is large text at every frame (foundations 12.4).
 */
public fun veilAlpha(zone: ChannelBounds, text: Color, veil: Color): Float {
    val textLuminance = luminance(text.toArgb())

    fun holds(alpha: Float): Boolean {
        val veiled = zone.under(veil.copy(alpha = alpha)).luminanceRange
        return contrastAgainst(luminance = textLuminance, range = veiled) >= Contrast.nonText
    }
    if (holds(alpha = 0f)) return 0f
    var clear = 0f
    var veiled = 1f
    repeat(VEIL_STEPS) {
        val middle = (clear + veiled) / 2
        if (holds(alpha = middle)) veiled = middle else clear = middle
    }
    return veiled
}

/** [layer] drawn source-over on an opaque colour, in encoded sRGB, rounded to 8 bit. */
internal fun over(layer: Color, background: Int): Int {
    fun channel(top: Float, index: Int) =
        (top * CHANNEL * layer.alpha + channelOf(argb = background, channel = index) * (1 - layer.alpha)).roundToInt()
    return argb(
        red = channel(top = layer.red, index = 0),
        green = channel(top = layer.green, index = 1),
        blue = channel(top = layer.blue, index = 2),
    )
}

// About 100 cells and 10 bisection steps per frame (palette decision 6.7).
private const val VEIL_STEPS = 10
