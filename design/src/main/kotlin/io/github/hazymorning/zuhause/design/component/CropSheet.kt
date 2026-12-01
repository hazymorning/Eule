package io.github.hazymorning.zuhause.design.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.geometry.center
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.toSize
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Haptics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.Strokes
import kotlin.math.roundToInt

/**
 * The part of a picked [image] to keep (components 7.22), the content of a [FullHeightSheet]. A frame
 * shows what is kept: a circle for a card image ([isCircle]), else the window's [frameRatio] (width
 * over height); outside it, side margins included, `Scrims.cropOutside` dims the image, which spans
 * the sheet's full width from under the head to the buttons. A drag moves the image and a pinch zooms it, from
 * filling the frame up to `Sizes.cropMaxZoom`. Use image hands over the kept part in image pixels.
 */
@Composable
public fun ColumnScope.CropSheet(
    image: ImageBitmap,
    isCircle: Boolean,
    frameRatio: Float,
    onUse: (IntRect) -> Unit,
    onCancel: () -> Unit,
) {
    var zoom by remember(image) { mutableFloatStateOf(1f) }
    var centre by remember(image) { mutableStateOf(Offset(x = image.width / 2f, y = image.height / 2f)) }
    var area by remember { mutableStateOf(Size.Zero) }
    val margin = with(LocalDensity.current) { Spacing.screenMargin.toPx() }
    val frame = frameRect(area = area, isCircle = isCircle, ratio = frameRatio, margin = margin)
    FullHeightHead(title = stringResource(R.string.edit_crop_heading), subLine = null, onClose = onCancel)
    Canvas(
        Modifier
            .fillMaxWidth()
            .weight(1f)
            .edgeToEdge(margin = Spacing.screenMargin)
            .clipToBounds()
            .onSizeChanged { area = it.toSize() }
            .pointerInput(image, frame) {
                detectTransformGestures { _, pan, gestureZoom, _ ->
                    val cover = coverScale(image = image, frame = frame.size)
                    zoom = (zoom * gestureZoom).coerceIn(minimumValue = 1f, maximumValue = Sizes.cropMaxZoom)
                    val kept = frame.size / (cover * zoom)
                    centre = clampCentre(centre = centre - pan / (cover * zoom), image = image, kept = kept)
                }
            },
    ) {
        val scale = coverScale(image = image, frame = frame.size) * zoom
        val shownCentre = clampCentre(centre = centre, image = image, kept = frame.size / scale)
        val topLeft = frame.center - shownCentre * scale
        drawImage(
            image = image,
            dstOffset = IntOffset(x = topLeft.x.roundToInt(), y = topLeft.y.roundToInt()),
            dstSize = IntSize(width = (image.width * scale).roundToInt(), height = (image.height * scale).roundToInt()),
        )
        drawFrame(frame = frame, isCircle = isCircle)
    }
    MainButton(
        text = stringResource(R.string.edit_crop_use),
        onTap = {
            val scale = coverScale(image = image, frame = frame.size) * zoom
            val half = frame.size / (2 * scale)
            val kept = clampCentre(centre = centre, image = image, kept = frame.size / scale)
            onUse(
                IntRect(
                    left = (kept.x - half.width).roundToInt(),
                    top = (kept.y - half.height).roundToInt(),
                    right = (kept.x + half.width).roundToInt(),
                    bottom = (kept.y + half.height).roundToInt(),
                ),
            )
        },
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.s4),
        isLarge = true,
        haptic = Haptics.undo,
    )
    CancelButton(onCancel = onCancel)
}

// The full width of the sheet, out over the content's side margins (components 7.22).
private fun Modifier.edgeToEdge(margin: Dp): Modifier =
    layout { measurable, constraints ->
        val extra = margin.roundToPx() * 2
        val placeable =
            measurable.measure(
                constraints.copy(minWidth = constraints.minWidth + extra, maxWidth = constraints.maxWidth + extra),
            )
        layout(width = constraints.maxWidth, height = placeable.height) { placeable.place(x = -extra / 2, y = 0) }
    }

// The frame: a circle of the width less the margins, or the largest rect of the ratio with the margin around it.
private fun frameRect(area: Size, isCircle: Boolean, ratio: Float, margin: Float): Rect {
    val room = Size(width = area.width - 2 * margin, height = area.height - 2 * margin)
    val frame =
        when {
            isCircle -> Size(width = room.minDimension, height = room.minDimension)
            room.width / room.height > ratio -> Size(width = room.height * ratio, height = room.height)
            else -> Size(width = room.width, height = room.width / ratio)
        }
    return Rect(offset = area.center - Offset(x = frame.width / 2, y = frame.height / 2), size = frame)
}

private fun DrawScope.drawFrame(frame: Rect, isCircle: Boolean) {
    val hole =
        Path().apply {
            if (isCircle) addOval(frame) else addRect(frame)
        }
    val outside =
        Path().apply {
            fillType = PathFillType.EvenOdd
            addRect(Rect(offset = Offset.Zero, size = size))
            addPath(hole)
        }
    drawPath(path = outside, color = Scrims.cropOutside)
    drawPath(path = hole, color = FixedColours.onImage, style = Stroke(Strokes.cropFrame.toPx()))
}

// The scale at which the image just covers the frame.
private fun coverScale(image: ImageBitmap, frame: Size): Float =
    if (frame.isEmpty()) 1f else maxOf(a = frame.width / image.width, b = frame.height / image.height)

// Keeps the kept part, [kept] image pixels around the centre, inside the image.
private fun clampCentre(centre: Offset, image: ImageBitmap, kept: Size): Offset {
    val half = kept / 2f
    val right = maxOf(a = half.width, b = image.width - half.width)
    val bottom = maxOf(a = half.height, b = image.height - half.height)
    return Offset(
        x = centre.x.coerceIn(minimumValue = half.width, maximumValue = right),
        y = centre.y.coerceIn(minimumValue = half.height, maximumValue = bottom),
    )
}
