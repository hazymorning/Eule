package io.github.hazymorning.zuhause.design.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix

/**
 * How a room's picture is set into the app, so that a photo reads as a part of the screen rather than a window cut into
 * it: a little of its colour and of its light taken back, more so in the dark theme, where a bright room would glare
 * beside the dark faces, and there its contrast eased and a faint veil of the page's tone laid over it as well. The
 * picture's own scrim does the rest ([Alphas.scrimFoot]).
 */
public object PictureLook {
    internal const val SATURATION_LIGHT: Float = 0.88f
    internal const val SATURATION_DARK: Float = 0.82f
    internal const val LIGHT_LIGHT: Float = 0.96f
    internal const val LIGHT_DARK: Float = 0.9f
    internal const val CONTRAST_DARK: Float = 0.94f

    /** The veil of the page's tone over a picture in the dark theme. */
    public const val VEIL_DARK: Float = 0.08f
}

/** The filter that calms a room's picture for the theme, as [PictureLook] says. */
@Composable
public fun calmPicture(): ColorFilter {
    val isDark = Zuhause.colours.isDark
    return remember(isDark) {
        val saturation = if (isDark) PictureLook.SATURATION_DARK else PictureLook.SATURATION_LIGHT
        val light = if (isDark) PictureLook.LIGHT_DARK else PictureLook.LIGHT_LIGHT
        val contrast = if (isDark) PictureLook.CONTRAST_DARK else 1f
        val matrix = ColorMatrix().apply { setToSaturation(saturation) }
        // Light scales every channel; contrast scales it again around the middle grey.
        val scale = light * contrast
        val lift = (1f - contrast) * MIDDLE
        matrix *= ColorMatrix().apply {
            setToScale(redScale = scale, greenScale = scale, blueScale = scale, alphaScale = 1f)
            this[RED, OFFSET] = lift
            this[GREEN, OFFSET] = lift
            this[BLUE, OFFSET] = lift
        }
        ColorFilter.colorMatrix(matrix)
    }
}

// The rows of a colour matrix and the column of what it adds to a channel, on a scale of 0 to 255.
private const val RED = 0
private const val GREEN = 1
private const val BLUE = 2
private const val OFFSET = 4
private const val MIDDLE = 127.5f
