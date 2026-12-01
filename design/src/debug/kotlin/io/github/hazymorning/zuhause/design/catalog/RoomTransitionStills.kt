package io.github.hazymorning.zuhause.design.catalog

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Radii
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.component.RoomCard
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.roomCardHeight
import io.github.hazymorning.zuhause.design.component.roomCardWidth
import io.github.hazymorning.zuhause.design.component.roomColourField
import io.github.hazymorning.zuhause.design.component.roomFallbackBounds
import io.github.hazymorning.zuhause.design.component.roomOutline
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.design.palette.BackdropPlace
import io.github.hazymorning.zuhause.design.palette.Palette
import io.github.hazymorning.zuhause.design.palette.Seed
import java.util.Locale

/**
 * The room transition's stills (decisions/room-transition.md §8, foundations 15), each drawn whole
 * in a window of the page's width and a phone's height from the parts `:design` owns: Home receding
 * under the scrim, the outline with the colour field or the settling picture (S, M and F), the card
 * foreground, the room's content rising, the travelling name at its lerped place, scale and colour
 * with its veil (and the card-style copy where the line breaks differ), and the room light's
 * disc-to-bar morph. A generated page shows a generated room, an image page an image room.
 */
internal val roomTransitionParts =
    CatalogEntry(
        name = "roomTransitionParts",
        states =
        mapOf(
            "opening" to @Composable { Stills(0f, FIRST_FRAME) },
            "moving" to @Composable { Stills(MOVING, NEARLY) },
            "atRest" to @Composable {
                Stills(1f)
                Labelled("no card to grow from · ${label(FALLBACK)}") { Still(progress = FALLBACK, hasCard = false) }
            },
            "longName" to @Composable {
                Labelled("42 characters · ${label(LONG_NAME_PROGRESS)}") {
                    Still(progress = LONG_NAME_PROGRESS, name = LONG_NAME_GERMAN)
                }
            },
        ),
    )

@Composable
private fun Stills(vararg progresses: Float) {
    progresses.forEach { progress -> Labelled(label(progress)) { Still(progress = progress) } }
}

@Composable
private fun Labelled(text: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(bottom = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
        Note(text, maxLines = 2)
        content()
    }
}

private fun label(progress: Float): String =
    String.format(
        Locale.ROOT,
        "progress %.2f · content %.2f · foreground %.2f · picture %.2f",
        progress,
        Motion.roomContentFade.valueAt(progress),
        1 - Motion.roomCardForegroundFade.valueAt(progress),
        1 - Motion.roomImageSettle.valueAt(progress),
    )

@Composable
private fun Still(progress: Float, name: String = ROOM, hasCard: Boolean = true) {
    val backdrop = rememberRoomBackdrop()
    val width = windowWidth()
    val height = width * PHONE_ASPECT
    val cardSize = DpSize(width = roomCardWidth(width), height = roomCardHeight())
    val places = remember { StillPlaces() }
    val frame =
        with(LocalDensity.current) {
            StillFrame(
                card = DpRect(origin = DpOffset(x = Spacing.screenMargin, y = CARD_TOP), size = cardSize).toRect(),
                window = Rect(offset = Offset.Zero, size = Size(width = width.toPx(), height = height.toPx())),
                progress = progress,
            )
        }
    Box(
        Modifier
            .fullBleed()
            .height(height)
            .clipToBounds()
            .onPlaced { places.frame = it },
    ) {
        HomeBeneath(frame = frame, cardSize = cardSize, name = name, places = places)
        AppTheme(backdrop = backdrop) {
            val backdropTop = AppTheme.palette.backdropTop
            Spacer(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawRect(Scrims.roomTransition(backdropTop = backdropTop, progress = progress)) },
            )
            Room(frame = frame, backdrop = backdrop, name = name, places = places, hasCard = hasCard)
            if (hasCard) {
                CardForeground(frame = frame, cardSize = cardSize, isOnImage = backdrop is BackdropImage)
                MorphingLight(frame = frame, isOnImage = backdrop is BackdropImage, places = places)
                TravellingName(frame = frame, name = name, backdrop = backdrop, places = places)
            }
        }
    }
}

// Home under the room: its backdrop and the room row, receding to Motion.homeRecede about its
// centre. The room's own card is invisible while the room is open; it says where its text starts.
@Composable
private fun HomeBeneath(frame: StillFrame, cardSize: DpSize, name: String, places: StillPlaces) {
    val home = LocalPageBackdrop.current.prepared?.backdrop ?: Backdrop.Generated(Seed.Home)
    val room = rememberRoomBackdrop()
    val recede = 1 - (1 - Motion.homeRecede) * frame.progress
    AppTheme(backdrop = home) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = recede
                    scaleY = recede
                },
        ) {
            BackdropView(home, BackdropPlace.Home, Modifier.matchParentSize())
            SectionHeading(
                text = "Rooms",
                modifier =
                Modifier
                    .padding(horizontal = Spacing.screenMargin)
                    .offset(y = CARD_TOP - Sizes.sectionHeadingHeight),
            )
            RoomCard(
                name = name,
                backdrop = room,
                temperature = ROOM_TEMPERATURE,
                light = oneLightOn,
                onOpen = {},
                onToggleLight = {},
                onEdit = null,
                modifier = Modifier.offset(x = Spacing.screenMargin, y = CARD_TOP).size(cardSize).alpha(0f),
                onTextTop = { places.textTop = it },
            )
            RoomCard(
                name = sampleRooms[1],
                backdrop = generatedRoom(1),
                temperature = ROOM_TEMPERATURE - 1,
                light = lightsOff,
                onOpen = {},
                onToggleLight = {},
                onEdit = null,
                modifier =
                Modifier
                    .offset(x = Spacing.screenMargin + cardSize.width + Spacing.cardGap, y = CARD_TOP)
                    .size(cardSize),
            )
        }
    }
}

// Inside the outline: the colour field or the settling picture, then the room's content.
@Composable
private fun Room(frame: StillFrame, backdrop: Backdrop, name: String, places: StillPlaces, hasCard: Boolean) {
    val room = AppTheme.palette
    val radius = with(LocalDensity.current) { Radii.roomCard.toPx() }
    val start = if (hasCard) frame.card else roomFallbackBounds(frame.window)
    val outline = roomOutline(card = start, window = frame.window, cardRadius = radius, progress = frame.progress)
    Box(
        Modifier
            .fillMaxSize()
            .graphicsLayer {
                clip = true
                shape = RoundRectShape(outline)
                alpha = if (hasCard) 1f else Motion.roomFallbackFade.valueAt(frame.progress)
            },
    ) {
        if (backdrop is BackdropImage) {
            PictureLayers(
                image = backdrop,
                frame = frame,
                card = frame.card.takeIf { hasCard },
                textTop = places.textTop,
            )
        } else {
            Spacer(
                Modifier
                    .fillMaxSize()
                    .drawBehind { drawColourField(room = room, outline = outline, progress = frame.progress) },
            )
        }
        TransitionRoomContent(
            name = name,
            backdrop = backdrop,
            progress = frame.progress,
            places = places,
            isTravelling = hasCard,
        )
    }
}

// The colour field: one gradient over the outline's rect, from the card face to the room's wash.
private fun DrawScope.drawColourField(room: Palette, outline: RoundRect, progress: Float) {
    translate(left = outline.left, top = outline.top) {
        val field = Size(width = outline.width, height = outline.height)
        drawRect(roomColourField(room = room, size = field, progress = progress), size = field)
    }
}

private const val FIRST_FRAME = 0.04f
private const val MOVING = 0.44f
private const val NEARLY = 0.82f
private const val FALLBACK = 0.5f
private const val LONG_NAME_PROGRESS = 0.3f
private val CARD_TOP = 240.dp
