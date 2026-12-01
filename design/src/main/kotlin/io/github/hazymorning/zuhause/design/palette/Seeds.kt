package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.util.lerp

/** Seed extraction from a backdrop image and the generated hues (foundations 9.6.2, 9.6.3). */
public object Seeds {
    /** An image is area-averaged to this many pixels before quantisation; its aspect is ignored. */
    public val sampleSize: IntSize = IntSize(width = 64, height = 48)

    /** Clusters of the k-means quantisation. */
    public val clusters: Int = 6

    /** At most this many k-means iterations. */
    public val iterations: Int = 20

    /** A cluster must be more colourful than this to seed a palette. */
    public val minChroma: Float = 0.02f

    /** It must also lie strictly between these lightnesses. */
    public val minLightness: Float = 0.25f
    public val maxLightness: Float = 0.92f

    /** The chroma of the seed when no cluster qualifies. */
    public val neutralChroma: Float = 0.01f

    /** The chroma cap outside the violet taper. */
    public val maxChroma: Float = 0.05f

    /** The chroma cap at 280–320°. */
    public val violetChroma: Float = 0.012f

    /** The 12 generated hues, in slot order: 30 · slot + 15. */
    public val generatedHues: List<Float> = List(size = GENERATED_SLOTS) { SLOT_WIDTH * it + SLOT_WIDTH / 2 }

    /** The chroma of a generated seed, before the cap. */
    public val generatedChroma: Float = 0.032f

    /** The walk from a key's preferred slot takes this many slots per step. */
    public val slotStep: Int = 5

    /**
     * The highest seed chroma at [hue]: [maxChroma], tapering to [violetChroma] at 280–320°, so that
     * no seed reads as purple-blue.
     */
    public fun chromaCap(hue: Float): Float {
        val h = hue.mod(FULL_TURN)
        val falling = (h - TAPER_START) / (VIOLET_START - TAPER_START)
        val rising = (h - VIOLET_END) / (TAPER_END - VIOLET_END)
        return when {
            h in VIOLET_START..VIOLET_END -> violetChroma
            h > TAPER_START && h < VIOLET_START -> lerp(start = maxChroma, stop = violetChroma, fraction = falling)
            h > VIOLET_END && h < TAPER_END -> lerp(start = violetChroma, stop = maxChroma, fraction = rising)
            else -> maxChroma
        }
    }
}

private const val GENERATED_SLOTS = 12

private const val SLOT_WIDTH = 30f

private const val FULL_TURN = 360f

// The cap holds at violetChroma from 280 to 320°, falling to it linearly from 250° and rising from it to 340°.
private const val TAPER_START = 250f
private const val VIOLET_START = 280f
private const val VIOLET_END = 320f
private const val TAPER_END = 340f
