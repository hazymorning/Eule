package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.Washes
import io.github.hazymorning.zuhause.design.component.CardSize
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.TextScrimAnchor
import io.github.hazymorning.zuhause.design.component.roomFaceBrush
import io.github.hazymorning.zuhause.design.component.scrimImage
import io.github.hazymorning.zuhause.design.component.scrimText
import io.github.hazymorning.zuhause.design.drawTextScrim
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import kotlin.math.roundToInt

/** Home's backdrop in a frame: the greeting, Home's name and an unlit surface over it. */
@Composable
internal fun HomeFrame() {
    Frame(BackdropPlace.Home) { _ ->
        val palette = AppTheme.palette
        Column(Modifier.padding(horizontal = Spacing.screenMargin, vertical = Spacing.s6)) {
            Line(text = "Good evening", style = TextStyles.support, colour = palette.onSurfaceMuted, maxLines = 1)
            Line(text = "Maple House", style = TextStyles.headingL, colour = palette.onSurface, maxLines = 2)
            Spacer(Modifier.height(Spacing.sectionGap))
            SurfaceSample()
        }
    }
}

/**
 * The top of a room in a frame: on an image the sharp top under its wash ramp, with the status-bar
 * strip, and the header at the top of the room-top text zone.
 */
@Composable
internal fun RoomFrame(name: String) {
    Frame(BackdropPlace.Room) { image ->
        val nameTop =
            if (image == null) Sizes.topBarHeight + Spacing.s2 else Scrims.roomTopHeight * Washes.roomTopRampEnd
        val palette = AppTheme.palette
        Column(Modifier.padding(horizontal = Spacing.screenMargin)) {
            Spacer(Modifier.height(nameTop))
            Line(text = name, style = TextStyles.headingL, colour = palette.onSurface, maxLines = 3)
            Spacer(Modifier.height(Spacing.s1))
            Line(text = ROOM_META, style = TextStyles.body, colour = palette.onSurfaceMuted, maxLines = 1)
            Spacer(Modifier.height(Spacing.s5))
            SurfaceSample()
        }
    }
}

/** The room card's face: the generated ramp at 160°, or the sharp image under its scrim, at rest and with an error. */
@Composable
internal fun RoomFaceFrame() {
    Frame(BackdropPlace.Room, showBackdrop = false) { image ->
        Column(
            Modifier.padding(horizontal = Spacing.screenMargin),
            verticalArrangement = Arrangement.spacedBy(Spacing.cardGap),
        ) {
            RoomFace(image, meta = "21.3° · 1 light on", warning = false)
            RoomFace(image, meta = "Lights didn't respond", warning = true)
        }
    }
}

@Composable
private fun RoomFace(image: BackdropImage?, meta: String, warning: Boolean) {
    val palette = AppTheme.palette
    val height = Sizes.roomCardHeight * maxOf(a = 1f, b = ROOM_CARD_GROWTH * TextStyles.fontScale)
    val scrim = remember { TextScrimAnchor() }
    val face =
        Modifier.drawBehind {
            if (image == null) {
                drawRect(roomFaceBrush(palette, size))
            } else {
                drawImageCentre(image.sharp)
                drawTextScrim(
                    scrim = if (warning) Scrims.roomCardImageWarning else Scrims.roomCardImage,
                    textTop = scrim.textTop,
                )
            }
        }
    val name = if (image == null) palette.onSurface else FixedColours.onImage
    val metaColour =
        when {
            warning && image == null -> palette.warning
            warning -> palette.warningOnImage
            image == null -> palette.onSurfaceMuted
            else -> FixedColours.onImageMuted
        }
    Box(
        Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(Radii.roomCard))
            .scrimImage(scrim)
            .then(face)
            .padding(start = Spacing.s6, top = Spacing.s5, end = Spacing.s5, bottom = Spacing.s5),
        contentAlignment = Alignment.BottomStart,
    ) {
        Column(Modifier.scrimText(scrim)) {
            Line(text = "Living Room", style = TextStyles.headingS, colour = name, maxLines = 2)
            Line(text = meta, style = TextStyles.body, colour = metaColour, maxLines = 1)
        }
    }
}

// A frame the width of the window, edge to edge past the page's margins, and as tall as a room's sharp
// top and one large card, standing for a window: an image is prepared for it at the phone's density,
// and the frame takes its palette.
@Composable
private fun Frame(place: BackdropPlace, showBackdrop: Boolean = true, content: @Composable (BackdropImage?) -> Unit) {
    val backdrop = LocalPageBackdrop.current.backdrop
    val density = LocalDensity.current.density
    BoxWithConstraints(Modifier.edgeToEdge()) {
        val window = DpSize(width = maxWidth, height = Scrims.roomTopHeight + Sizes.cardHeightLarge)
        val prepared =
            remember(backdrop, window, place) {
                backdrop.prepare(window = window, pixelsPerDp = density, place = place)
            }
        AppTheme(backdrop = prepared.backdrop) {
            Box(if (showBackdrop) Modifier.size(window) else Modifier.fillMaxWidth()) {
                if (showBackdrop) BackdropView(prepared.backdrop, place, Modifier.matchParentSize())
                content(prepared.backdrop as? BackdropImage)
            }
        }
    }
}

// The first card under the header: an unlit light card as a room shows it.
@Composable
private fun SurfaceSample() {
    LightCard(
        name = "Ceiling light",
        icon = R.drawable.icon_light_ceiling,
        size = CardSize.Wide,
        isOn = false,
        brightness = null,
        hasDetails = true,
        onToggle = {},
        onBrightnessChange = {},
        onBrightnessChangeFinished = {},
        onOpenDetails = {},
        onOpenUnavailable = {},
        onEdit = {},
    )
}

@Composable
private fun Line(text: String, style: TextStyle, colour: Color, maxLines: Int) {
    BasicText(text = text, style = style, color = { colour }, maxLines = maxLines, overflow = TextOverflow.Ellipsis)
}

// Widens the frame by the page's margin on each side, so it spans the window.
private fun Modifier.edgeToEdge(): Modifier =
    layout { measurable, constraints ->
        val margin = Spacing.screenMargin.roundToPx()
        val width = constraints.maxWidth + 2 * margin
        val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
        layout(width = constraints.maxWidth, height = placeable.height) { placeable.place(x = -margin, y = 0) }
    }

private fun DrawScope.drawImageCentre(image: ImageBitmap) {
    val scale = maxOf(a = size.width / image.width, b = size.height / image.height)
    val source = IntSize(width = (size.width / scale).roundToInt(), height = (size.height / scale).roundToInt())
    drawImage(
        image = image,
        srcOffset = IntOffset(x = (image.width - source.width) / 2, y = (image.height - source.height) / 2),
        srcSize = source,
        dstSize = IntSize(width = size.width.roundToInt(), height = size.height.roundToInt()),
    )
}

// The room card grows with 0.8 of the font scale (components 4.1).
private const val ROOM_CARD_GROWTH = 0.8f

private const val ROOM_META = "21.3° · 46% humidity"
