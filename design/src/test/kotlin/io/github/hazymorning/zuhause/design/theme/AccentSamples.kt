package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

private const val FULL_TURN = 360
private const val HUE_STEP = 30
private val LIGHTNESSES = listOf(0.2, 0.4, 0.6, 0.8, 0.95)
private val CHROMAS = listOf(0.02, 0.08, 0.16, 0.32)
private val TYPED =
    listOf(
        "#FFFFFF",
        "#000000",
        "#808080",
        "#FF0000",
        "#FFFF00",
        "#00FF00",
        "#00FFFF",
        "#0000FF",
        "#FF00FF",
        "#017C59",
        "#2F62AC",
        "#B45922",
        "#94436D",
    )

/**
 * Accents to hold the theme's guarantees against: Neutral, and own colours all around the wheel, from dark to light and
 * from grey to as colourful as sRGB holds, in the whole steps a hex code names, with the colours a user is likely to
 * type and the concept's four.
 */
internal val sampleAccents: List<Accent> =
    listOf(Accent.Neutral) +
        (0 until FULL_TURN step HUE_STEP).flatMap { hue ->
            LIGHTNESSES.flatMap { lightness ->
                CHROMAS.map { chroma -> Accent.Own(Color(oklch(lightness, chroma, hue.toDouble()).toArgb())) }
            }
        } +
        TYPED.map { code -> Accent.Own(checkNotNull(colourOfHex(code))) }

/** How far two hues in degrees lie apart around the wheel. */
internal fun hueTurn(one: Double, other: Double): Double {
    val turn = abs(one - other) % FULL_TURN
    return minOf(turn, FULL_TURN - turn)
}
