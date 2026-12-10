package io.github.hazymorning.zuhause.design.edit

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.room.photoScrim
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.rounded
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * A [picture] filling a frame of [aspect], a room card's width to its height, darkened towards its foot as a picture
 * with words on it is ([photoScrim]), yet clearer than on the card, so that what it shows can be chosen: a drag moves
 * the picture to choose the part the frame shows. [position] is where that part lies in what the frame leaves over of
 * the picture, from 0 to 1 across and down.
 */
@Composable
public fun PictureCrop(
    picture: ImageBitmap,
    aspect: Float,
    position: Offset,
    onPositionChange: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val current by rememberUpdatedState(position)
    val change by rememberUpdatedState(onPositionChange)
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .aspectRatio(aspect)
            .clip(rounded(Radii.card))
            .cropDrag(picture = picture, position = { current }, onPositionChange = { change(it) })
            .drawWithContent {
                val over = overflow(picture, size)
                val scale = cover(picture, size)
                val left = -(over.width * current.x).roundToInt()
                val top = -(over.height * current.y).roundToInt()
                val width = (picture.width * scale).roundToInt()
                val height = (picture.height * scale).roundToInt()
                drawImage(
                    image = picture,
                    dstOffset = IntOffset(x = left, y = top),
                    dstSize = IntSize(width = width, height = height),
                )
                drawContent()
            },
    ) {
        Spacer(Modifier.matchParentSize().background(photoScrim))
    }
}

// A drag moves the picture under the frame with the finger.
private fun Modifier.cropDrag(
    picture: ImageBitmap,
    position: () -> Offset,
    onPositionChange: (Offset) -> Unit,
): Modifier =
    pointerInput(picture) {
        detectDragGestures { pointer, drag ->
            pointer.consume()
            val over = overflow(picture, Size(width = size.width.toFloat(), height = size.height.toFloat()))
            val current = position()
            onPositionChange(
                Offset(
                    x = moved(fraction = current.x, by = drag.x, over = over.width),
                    y = moved(fraction = current.y, by = drag.y, over = over.height),
                ),
            )
        }
    }

// The scale at which the picture just covers the frame.
private fun cover(picture: ImageBitmap, frame: Size): Float =
    max(a = frame.width / picture.width, b = frame.height / picture.height)

// How far the covering picture reaches past the frame, across and down.
private fun overflow(picture: ImageBitmap, frame: Size): Size {
    val scale = cover(picture, frame)
    return Size(width = picture.width * scale - frame.width, height = picture.height * scale - frame.height)
}

// A drag of [by] moves the picture with the finger, so the part shown moves the other way.
private fun moved(fraction: Float, by: Float, over: Float): Float =
    if (over <= 0f) fraction else (fraction - by / over).coerceIn(minimumValue = 0f, maximumValue = 1f)
