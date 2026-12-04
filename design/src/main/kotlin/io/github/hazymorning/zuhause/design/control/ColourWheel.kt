package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.theme.FixedColours
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

/**
 * A wheel of colours to pick a [hue] in degrees and a [saturation] from: the hues around its rim, red at the right and
 * on clockwise through yellow, green, cyan, blue and magenta, each paler towards the middle, which is white. A touch
 * picks the colour under the finger and a drag carries it along, past the rim along the rim; the thumb, a disc of the
 * colour picked as light as [value] says, shows where, as a slider's thumb does, collared in [face], the surface it
 * lies on. [onPick] follows the finger, [onPicked] comes when it lifts. [description] names it for TalkBack, which
 * reads the colour picked as [valueText].
 */
@Composable
internal fun ColourWheel(
    hue: Float,
    saturation: Float,
    value: Float,
    onPick: (hue: Float, saturation: Float) -> Unit,
    onPicked: () -> Unit,
    description: String,
    valueText: String,
    modifier: Modifier = Modifier,
    face: Color = Zuhause.colours.surfaceOn,
) {
    val isDark = Zuhause.colours.isDark
    val pick by rememberUpdatedState(onPick)
    val picked by rememberUpdatedState(onPicked)
    Canvas(
        modifier =
        modifier
            .widthIn(max = Sizes.colourWheel)
            .fillMaxWidth()
            .aspectRatio(1f)
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    down.consume()
                    pickAt(down.position, size, this@pointerInput, pick)
                    drag(down.id) { change ->
                        change.consume()
                        pickAt(change.position, size, this@pointerInput, pick)
                    }
                    picked()
                }
            }
            .semantics {
                contentDescription = description
                stateDescription = valueText
            },
    ) {
        val radius = rimRadius(size.minDimension, this)
        drawCircle(brush = Brush.sweepGradient(hues, center), radius = radius)
        drawCircle(brush = Brush.radialGradient(listOf(Color.White, Color.Transparent), center, radius), radius = radius)
        val angle = Math.toRadians(hue.toDouble())
        val reach = saturation.coerceIn(0f, 1f) * radius
        drawThumb(
            centre = center + Offset(x = (cos(angle) * reach).toFloat(), y = (sin(angle) * reach).toFloat()),
            radius = Sizes.wheelThumb.toPx() / 2,
            fill = Color.hsv(hue = hue.coerceIn(0f, FULL_TURN), saturation = saturation, value = value),
            border = null,
            collar = face,
            shadow = if (isDark) null else FixedColours.thumbShadow,
        )
    }
}

// The hue and saturation under [position] on a wheel of [size], which [pick] takes: on the rim where it lies beyond.
private fun pickAt(position: Offset, size: IntSize, density: Density, pick: (Float, Float) -> Unit) {
    val centre = Offset(size.width / 2f, size.height / 2f)
    val radius = rimRadius(minOf(size.width, size.height).toFloat(), density)
    val towards = position - centre
    val hue = (Math.toDegrees(atan2(towards.y, towards.x).toDouble()).toFloat() + FULL_TURN) % FULL_TURN
    pick(hue, (towards.getDistance() / radius).coerceIn(0f, 1f))
}

// How far the wheel's rim lies from its middle on a square [side] wide: the thumb, collar and all, stays inside it.
private fun rimRadius(side: Float, density: Density): Float =
    with(density) { side / 2 - Sizes.wheelThumb.toPx() / 2 - Sizes.thumbCollar.toPx() * 2 }

// The hues around the rim, at full strength: each step between two of them is one of the colour wheel's six.
private val hues =
    listOf(Color.Red, Color.Yellow, Color.Green, Color.Cyan, Color.Blue, Color.Magenta, Color.Red)

private const val FULL_TURN = 360f
