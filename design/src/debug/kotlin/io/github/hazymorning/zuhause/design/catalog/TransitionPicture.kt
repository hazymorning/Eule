package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.component.RoomBackdrop
import io.github.hazymorning.zuhause.design.drawTextScrim
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import kotlin.math.roundToInt
import androidx.compose.ui.geometry.lerp as lerpOffset
import androidx.compose.ui.util.lerp as lerpFloat

/**
 * The settling picture of an image room (foundations 12.4.3): S and M (the room's backdrop: soft
 * layer under its wash, the sharp top) and F (the sharp picture under the card's scrim, anchored
 * where the card drew it), in one box moved from the card's crop to the window; F fades out over
 * `Motion.roomImageSettle`. Without a [card], the box is the window and F is gone.
 */
@Composable
internal fun PictureLayers(image: BackdropImage, frame: StillFrame, card: Rect?, textTop: Float) {
    val move = pictureMove(frame = frame, card = card)
    val anchor = card?.let { scrimAnchor(frame = frame, textTop = textTop) }
    val settled = if (card == null) 0f else 1 - Motion.roomImageSettle.valueAt(frame.progress)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                transformOrigin = TransformOrigin(pivotFractionX = 0f, pivotFractionY = 0f)
                scaleX = move.scale
                scaleY = move.scale
                translationX = move.translation.x
                translationY = move.translation.y
            },
    ) {
        RoomBackdrop(image = image, isTopBarFilled = { false })
        Spacer(Modifier.fillMaxSize().drawBehind { drawSharp(image = image, alpha = settled, textTop = anchor) })
    }
}

/** How the window-sized picture box is scaled and moved at a frame: the card's crop at 0, the window at 1. */
internal data class PictureMove(val scale: Float, val translation: Offset)

internal fun pictureMove(frame: StillFrame, card: Rect?): PictureMove {
    if (card == null) return PictureMove(scale = 1f, translation = Offset.Zero)
    val window = frame.window
    val atCard = maxOf(a = card.width / window.width, b = card.height / window.height)
    val origin = card.center - Offset(x = window.width * atCard / 2, y = window.height * atCard / 2)
    return PictureMove(
        scale = lerpFloat(start = atCard, stop = 1f, fraction = frame.progress),
        translation = lerpOffset(start = origin, stop = Offset.Zero, fraction = frame.progress),
    )
}

/** The card's text-block top, where its scrim reaches its flat alpha, in the picture box's pixels. */
internal fun scrimAnchor(frame: StillFrame, textTop: Float): Float {
    val atCard = pictureMove(frame = frame.copy(progress = 0f), card = frame.card)
    return (frame.card.top + textTop - atCard.translation.y) / atCard.scale
}

/**
 * How much of the card scrim's flat alpha lies at [zoneTop] (frame pixels) in F at this frame:
 * 0 above its ramp, 1 from the card's text top down.
 */
internal fun scrimCover(frame: StillFrame, zoneTop: Float, textTop: Float, ramp: Float): Float {
    val move = pictureMove(frame = frame, card = frame.card)
    val atCard = pictureMove(frame = frame.copy(progress = 0f), card = frame.card).scale
    val anchor = scrimAnchor(frame = frame, textTop = textTop)
    val top = (zoneTop - move.translation.y) / move.scale
    val rampInBox = ramp / atCard
    return ((top - (anchor - rampInBox)) / rampInBox).coerceIn(minimumValue = 0f, maximumValue = 1f)
}

/** [zone], in the frame's pixels, in pixels of the sharp image as the picture box shows it at this frame. */
internal fun sharpRect(image: BackdropImage, frame: StillFrame, zone: Rect): Rect {
    val move = pictureMove(frame = frame, card = frame.card)
    val window = frame.window
    val sharp = image.sharp
    val cover = maxOf(a = window.width / sharp.width, b = window.height / sharp.height)
    val inset = Offset(x = (window.width - sharp.width * cover) / 2, y = (window.height - sharp.height * cover) / 2)

    fun toSharp(point: Offset): Offset = ((point - move.translation) / move.scale - inset) / cover
    return Rect(topLeft = toSharp(zone.topLeft), bottomRight = toSharp(zone.bottomRight))
}

private fun DrawScope.drawSharp(image: BackdropImage, alpha: Float, textTop: Float?) {
    if (alpha <= 0f) return
    drawContext.canvas.saveLayer(Rect(Offset.Zero, size), Paint().apply { this.alpha = alpha })
    val sharp = image.sharp
    val scale = maxOf(a = size.width / sharp.width, b = size.height / sharp.height)
    val source = IntSize(width = (size.width / scale).roundToInt(), height = (size.height / scale).roundToInt())
    drawImage(
        image = sharp,
        srcOffset = IntOffset(x = (sharp.width - source.width) / 2, y = (sharp.height - source.height) / 2),
        srcSize = source,
        dstSize = IntSize(width = size.width.roundToInt(), height = size.height.roundToInt()),
    )
    if (textTop != null) drawTextScrim(scrim = Scrims.roomCardImage, textTop = textTop)
    drawContext.canvas.restore()
}
