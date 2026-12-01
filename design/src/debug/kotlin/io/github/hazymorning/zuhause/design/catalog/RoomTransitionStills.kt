package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.RoomCardForeground
import io.github.hazymorning.zuhause.design.component.RoomLightBar
import io.github.hazymorning.zuhause.design.component.roomCardHeight
import io.github.hazymorning.zuhause.design.component.roomCardWidth
import io.github.hazymorning.zuhause.design.component.roomColourField
import io.github.hazymorning.zuhause.design.component.roomFallbackBounds
import io.github.hazymorning.zuhause.design.component.roomOutline
import io.github.hazymorning.zuhause.design.drawTextScrim
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.Palette
import java.util.Locale
import kotlin.math.roundToInt

/**
 * The room transition's parts that live in `:design`, as stills at the progress values of
 * foundations 15: the outline, the colour field or settling picture, the scrim over Home, the card
 * foreground fading and the room's content rising. The travelling name and the room light's morph
 * belong to the transition itself, in `:app`, whose specimen `roomTransition` renders the full
 * stills. The settling picture's scrim is anchored where a real room card puts its text.
 */
internal val roomTransitionParts =
    pagedEntry(
        name = "roomTransitionParts",
        states =
        listOf(0f, 0.04f, 0.44f, 0.82f, 1f).map { progress ->
            LabelledState(stillLabel(progress)) { Still(progress = progress, hasCard = true) }
        } +
            LabelledState("no card to grow from · " + stillLabel(FALLBACK)) { Still(FALLBACK, hasCard = false) },
        perPage = 3,
    )

private fun stillLabel(progress: Float): String =
    String.format(
        Locale.ROOT,
        "progress %.2f · content %.2f · foreground %.2f · picture %.2f",
        progress,
        Motion.roomContentFade.valueAt(progress),
        1 - Motion.roomCardForegroundFade.valueAt(progress),
        1 - Motion.roomImageSettle.valueAt(progress),
    )

// A window of the page's width at a phone's aspect over Home's backdrop, with the room growing
// from a room card at the start of the room row.
@Composable
private fun Still(progress: Float, hasCard: Boolean) {
    val backdrop = rememberRoomBackdrop()
    val width = windowWidth()
    val height = width * STILL_ASPECT
    val cardHeight = roomCardHeight()
    val cardSize = DpSize(width = roomCardWidth(width), height = cardHeight)
    val cardBounds = DpRect(origin = DpOffset(x = Spacing.screenMargin, y = CARD_TOP), size = cardSize)
    val card = with(LocalDensity.current) { cardBounds.toRect() }
    var textTop by remember { mutableFloatStateOf(card.height) }
    // The real card, invisible, says where its text block starts.
    RoomCard(
        name = ROOM,
        backdrop = backdrop,
        temperature = ROOM_TEMPERATURE,
        light = oneLightOn,
        onOpen = {},
        onToggleLight = {},
        onEdit = null,
        modifier = Modifier.size(cardSize).alpha(0f),
        onTextTop = { textTop = it },
    )
    AppTheme(backdrop = backdrop) {
        val room = AppTheme.palette
        val image = (backdrop as? BackdropImage)?.takeIf { hasCard }
        Box(
            Modifier
                .fullBleed()
                .height(height)
                .drawBehind {
                    drawGrowingRoom(
                        room = room,
                        card = card.takeIf { hasCard },
                        image = image,
                        progress = progress,
                        textTop = textTop,
                    )
                },
        ) {
            if (hasCard) {
                CardForeground(
                    isOnImage = backdrop is BackdropImage,
                    top = CARD_TOP + cardHeight,
                    progress = progress,
                )
            }
            RoomContent(progress)
        }
    }
}

// The scrim over Home, then inside the outline the colour field and, for an image room, the card's
// sharp picture settling. Without a card, the outline grows from the fallback bounds and fades in.
private fun DrawScope.drawGrowingRoom(
    room: Palette,
    card: Rect?,
    image: BackdropImage?,
    progress: Float,
    textTop: Float,
) {
    val window = Rect(offset = Offset.Zero, size = size)
    drawRect(Scrims.roomTransition(backdropTop = room.backdropTop, progress = progress))
    val outline =
        roomOutline(
            card = card ?: roomFallbackBounds(window),
            window = window,
            cardRadius = Radii.roomCard.toPx(),
            progress = progress,
        )
    val fieldAlpha = if (card == null) Motion.roomFallbackFade.valueAt(progress) else 1f
    clipPath(Path().apply { addRoundRect(outline) }) {
        translate(left = outline.left, top = outline.top) {
            val field = Size(width = outline.width, height = outline.height)
            drawRect(roomColourField(room = room, size = field, progress = progress), size = field, alpha = fieldAlpha)
            if (image != null) {
                drawPicture(
                    image = image,
                    size = field,
                    alpha = 1 - Motion.roomImageSettle.valueAt(progress),
                    // The scrim's anchor moves with the picture, from the card's crop to the window's.
                    textTop = textTop * field.height / (card?.height ?: field.height),
                )
            }
        }
    }
}

// The card's meta line at its place, fading out.
@Composable
private fun CardForeground(isOnImage: Boolean, top: Dp, progress: Float) {
    val alpha = 1 - Motion.roomCardForegroundFade.valueAt(progress)
    RoomCardForeground(
        temperature = ROOM_TEMPERATURE,
        light = oneLightOn,
        isOnImage = isOnImage,
        modifier = Modifier.offset(x = Spacing.screenMargin + Spacing.s6, y = top - CARD_META_FROM_BOTTOM).alpha(alpha),
    )
}

// The room's content below its header: it fades in and rises by Motion.roomContentRise.
@Composable
private fun RoomContent(progress: Float) {
    val content = Motion.roomContentFade.valueAt(progress)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = Spacing.screenMargin)
            .graphicsLayer {
                alpha = content
                translationY = (Motion.roomContentRise * (1 - content)).toPx()
            },
    ) {
        Spacer(Modifier.height(CONTENT_TOP))
        RoomLightBar(
            light = oneLightOn,
            onToggle = {},
            onBrightnessChange = {},
            onBrightnessChangeFinished = {},
            onEdit = {},
            modifier = Modifier.width(windowWidth() - Spacing.screenMargin * 2),
        )
    }
}

private fun DrawScope.drawPicture(image: BackdropImage, size: Size, alpha: Float, textTop: Float) {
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
    drawTextScrim(scrim = Scrims.roomCardImage, textTop = textTop)
    drawContext.canvas.restore()
}

private const val FALLBACK = 0.5f
private const val STILL_ASPECT = 1.6f
private val CARD_TOP = 240.dp
private val CARD_META_FROM_BOTTOM = 42.dp

private val CONTENT_TOP = 320.dp
