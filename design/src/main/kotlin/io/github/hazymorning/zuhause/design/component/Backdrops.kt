package io.github.hazymorning.zuhause.design.component

import android.graphics.Matrix
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositeShader
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.ImageShader
import androidx.compose.ui.graphics.LinearGradientShader
import androidx.compose.ui.graphics.Shader
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Gradients
import io.github.hazymorning.zuhause.design.LocalTheme
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Washes
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.Wash
import io.github.hazymorning.zuhause.design.palette.washFloor
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/** A generated backdrop (foundations 9.6.7): the palette's wash, drawn live over the whole area. */
@Composable
public fun GeneratedBackdrop(modifier: Modifier = Modifier) {
    val palette = AppTheme.palette
    Spacer(modifier.fillMaxSize().drawBehind { drawWash(palette) })
}

/** Home's backdrop image: the soft layer under the wash at the image's solved alpha (foundations 8.4). */
@Composable
public fun HomeBackdrop(image: BackdropImage, modifier: Modifier = Modifier) {
    val wash = washOf(image = image, place = BackdropPlace.Home)
    Spacer(modifier.fillMaxSize().drawBehind { drawSoftLayer(soft = image.soft, wash = wash) })
}

/**
 * A room's backdrop image: the soft layer under the wash, fixed, and the sharp top of the room
 * (foundations 8.5) moved up by [scroll] pixels, read in the draw phase, so that it scrolls away with
 * the header. While the top bar has no fill ([isTopBarFilled], read in the draw phase, false at
 * scroll position 0), `Scrims.systemBar` lies at the window's top over the part of the sharp top
 * still on screen; once the bar has its fill, the fill covers the status bar instead.
 */
@Composable
public fun RoomBackdrop(
    image: BackdropImage,
    isTopBarFilled: () -> Boolean,
    modifier: Modifier = Modifier,
    scroll: () -> Float = { 0f },
) {
    val backdropTop = AppTheme.palette.backdropTop
    val rampEnd = image.fit.getValue(LocalTheme.current).roomTopRampEnd
    val wash = washOf(image = image, place = BackdropPlace.Room)
    val statusBar = WindowInsets.statusBars.getTop(LocalDensity.current).toFloat()
    Spacer(
        modifier
            .fillMaxSize()
            .drawWithCache {
                val top = Size(width = size.width, height = Scrims.roomTopHeight.toPx())
                val shader =
                    roomTopShader(sharp = image.sharp, backdropTop = backdropTop, rampEnd = rampEnd, window = size)
                val sharpTop = ShaderBrush(shader)
                val strip = Size(width = size.width, height = statusBar + Scrims.systemBar.length.toPx())
                val scrim = Scrims.systemBar.colour
                val stripBrush =
                    Brush.verticalGradient(
                        0f to scrim,
                        statusBar / strip.height to scrim,
                        1f to scrim.copy(alpha = 0f),
                        endY = strip.height,
                    )
                onDrawBehind {
                    drawSoftLayer(soft = image.soft, wash = wash)
                    val offset = scroll()
                    translate(top = -offset) { drawRect(brush = sharpTop, size = top) }
                    if (!isTopBarFilled()) {
                        clipRect(bottom = top.height - offset) { drawRect(brush = stripBrush, size = strip) }
                    }
                }
            },
    )
}

/** The wash, `backdropTop` to `backdropBottom`, over the whole draw area; Compose's paint dithers it. */
public fun DrawScope.drawWash(palette: Palette) {
    drawRect(Brush.verticalGradient(listOf(palette.backdropTop, palette.backdropBottom)))
}

/**
 * The room face of [palette] over [size]: a linear gradient from `roomFaceStart` to `roomFaceEnd`
 * at [angle] degrees as in CSS, which the room transition turns towards the wash's 180.
 */
public fun roomFaceBrush(palette: Palette, size: Size, angle: Float = Gradients.roomFaceAngle): Brush {
    val radians = Math.toRadians(angle.toDouble())
    val direction = Offset(x = sin(radians).toFloat(), y = -cos(radians).toFloat())
    val half = (abs(size.width * direction.x) + abs(size.height * direction.y)) / 2
    val centre = Offset(x = size.width / 2, y = size.height / 2)
    return Brush.linearGradient(
        colors = listOf(palette.roomFaceStart, palette.roomFaceEnd),
        start = centre - direction * half,
        end = centre + direction * half,
    )
}

@Composable
private fun washOf(image: BackdropImage, place: BackdropPlace): Wash {
    val palette = AppTheme.palette
    val theme = LocalTheme.current
    return Wash(
        top = palette.backdropTop.toArgb(),
        bottom = palette.backdropBottom.toArgb(),
        floor = washFloor(place = place, theme = theme),
        washAlpha = image.fit.getValue(theme).washAlpha,
    )
}

private fun DrawScope.drawSoftLayer(soft: ImageBitmap, wash: Wash) {
    val scale = maxOf(a = size.width / soft.width, b = size.height / soft.height)
    val source = Size(width = size.width / scale, height = size.height / scale)
    drawImage(
        image = soft,
        srcOffset =
        IntOffset(
            x = ((soft.width - source.width) / 2).roundToInt(),
            y = ((soft.height - source.height) / 2).roundToInt(),
        ),
        srcSize = IntSize(width = source.width.roundToInt(), height = source.height.roundToInt()),
        dstSize = IntSize(width = size.width.roundToInt(), height = size.height.roundToInt()),
        filterQuality = FilterQuality.Low,
    )
    val stops = wash.stops.map { (fraction, colour) -> fraction to Color(colour) }
    drawRect(Brush.verticalGradient(colorStops = stops.toTypedArray()))
}

// The sharp image, aspect-cover over the window, under the wash ramp to backdropTop at rampEnd,
// faded out by the mask over Scrims.roomTopHeight.
private fun Density.roomTopShader(sharp: ImageBitmap, backdropTop: Color, rampEnd: Float, window: Size): Shader {
    val height = Scrims.roomTopHeight.toPx()
    val scale = maxOf(a = window.width / sharp.width, b = window.height / sharp.height)
    val image = ImageShader(sharp)
    image.setLocalMatrix(
        Matrix().apply {
            setScale(scale, scale)
            postTranslate((window.width - sharp.width * scale) / 2, (window.height - sharp.height * scale) / 2)
        },
    )
    val ramp =
        LinearGradientShader(
            from = Offset(x = 0f, y = Washes.roomTopRampStart * height),
            to = Offset(x = 0f, y = Washes.roomTopRampEnd * height),
            colors = listOf(backdropTop.copy(alpha = 0f), backdropTop.copy(alpha = rampEnd)),
        )
    val mask =
        LinearGradientShader(
            from = Offset(x = 0f, y = Scrims.roomTopMaskStart * height),
            to = Offset(x = 0f, y = height),
            colors = listOf(Color.Black, Color.Transparent),
        )
    return CompositeShader(
        dst = CompositeShader(dst = image, src = ramp, blendMode = BlendMode.SrcOver),
        src = mask,
        blendMode = BlendMode.DstIn,
    )
}
