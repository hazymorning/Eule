package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * A linear gradient at [degrees] as CSS draws one: 0 points up, angles turn clockwise, and the line
 * is long enough that the first and last stops reach the corners.
 */
internal fun angledGradient(degrees: Double, vararg stops: Pair<Float, Color>): Brush =
    object : ShaderBrush() {
        override fun createShader(size: Size): Shader {
            val angle = degrees * PI / HALF_TURN
            val dx = sin(angle).toFloat()
            val dy = -cos(angle).toFloat()
            val half = (abs(size.width * dx) + abs(size.height * dy)) / 2
            val centre = Offset(x = size.width / 2, y = size.height / 2)
            return LinearGradientShader(
                from = centre - Offset(x = dx * half, y = dy * half),
                to = centre + Offset(x = dx * half, y = dy * half),
                colors = stops.map { it.second },
                colorStops = stops.map { it.first },
            )
        }
    }

/** The weather wash. */
internal fun weatherGradient(colours: Colours): Brush =
    angledGradient(WEATHER_ANGLE, 0f to colours.weatherStart, 1f to colours.weatherEnd)

/** The wash of a room without a picture. */
internal fun toneGradient(colours: Colours, tone: RoomTone): Brush =
    angledGradient(TONE_ANGLE, 0f to colours.toneStart(tone), 1f to colours.tone(tone))

/** The stand-in cover of media without artwork. */
internal val artworkGradient: Brush =
    angledGradient(
        TONE_ANGLE,
        0f to FixedColours.artworkStart,
        FixedColours.artworkMiddleStop to FixedColours.artworkMiddle,
        1f to FixedColours.artworkEnd,
    )

private const val HALF_TURN = 180.0
private const val WEATHER_ANGLE = 155.0
private const val TONE_ANGLE = 135.0
