package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.card.tileHeight
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A room's card in Home's row of rooms, a tile and a half wide and as tall as [roomCardHeight]: its picture, calmed and
 * darkened towards its foot, or the face of a room without one; its [name] and [summary] in the lower corner, as far
 * from the card's side as from its foot under their letters ([Spacing.roomCardWords]), the summary in a second ink as a
 * tile's state is; and the [light] switch at its top end, where a tile has its round action, in the accent while the
 * room's lights are on, else raised off the face of a room without a picture as a tile's that is off. A tap opens the
 * room. In edit mode ([isEditing]) the grip stands where the switch is.
 */
@Composable
public fun RoomCard(
    name: String,
    summary: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    light: RoomLight? = null,
    isEditing: Boolean = false,
) {
    Box(
        modifier =
        modifier
            .height(roomCardHeight())
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(concentric(Radii.card))),
    ) {
        RoomBackdrop(picture = picture, scrimFrom = CARD_SCRIM)
        Box(modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.inset)) {
            GripOr(isEditing = isEditing, grip = { EditGrip(tone = cardTone(picture), size = Sizes.tileAction) }) {
                if (light != null) LightSwitch(light = light, onPicture = picture != null)
            }
        }
        RoomName(
            name = name,
            summary = summary,
            onPicture = picture != null,
            isTile = false,
            modifier =
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(
                    start = Spacing.roomCardWords,
                    top = Spacing.inset,
                    end = Spacing.inset,
                    bottom = Spacing.roomCardWords,
                )
                .endingOnWords(),
        )
    }
}

/**
 * The height of a room's card in Home's row of rooms: a tile's at the phone's font scale ([tileHeight]), so that its
 * words and its switch have a tile's room at any scale, and [Sizes.roomCardRise] more, in which its picture shows the
 * room.
 */
@Composable
public fun roomCardHeight(): Dp = tileHeight() + Sizes.roomCardRise

/**
 * A room's tile in Home's rooms grid, as tall as a device's tile, so that a grid of rooms and the favourites under it
 * keep one line: its picture or the face of a room without one, and its [name] and [summary] at the foot. A tap opens
 * the room. In edit mode ([isEditing]) a grip stands at its top end.
 */
@Composable
public fun RoomTile(
    name: String,
    summary: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    isEditing: Boolean = false,
) {
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .height(tileHeight())
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(concentric(Radii.card))),
    ) {
        RoomBackdrop(picture = picture, scrimFrom = TILE_SCRIM)
        if (isEditing) {
            Box(Modifier.align(Alignment.TopEnd).padding(Spacing.inset)) {
                EditGrip(tone = cardTone(picture), size = Sizes.tileAction)
            }
        }
        RoomName(
            name = name,
            summary = summary,
            onPicture = picture != null,
            isTile = true,
            modifier = Modifier.align(Alignment.BottomStart).padding(Spacing.inset),
        )
    }
}

@Composable
private fun RoomName(name: String, summary: String, onPicture: Boolean, isTile: Boolean, modifier: Modifier) {
    val ink = roomInk(onPicture = onPicture)
    Column(modifier = modifier) {
        Text(
            text = name,
            style = if (isTile) Zuhause.type.heading else Zuhause.type.title,
            colour = ink.strong,
            maxLines = if (isTile) 2 else 1,
        )
        Text(
            text = summary,
            style = Zuhause.type.label,
            colour = ink.muted,
            maxLines = 1,
            modifier = Modifier.padding(top = Spacing.line),
        )
    }
}

@Composable
private fun LightSwitch(light: RoomLight, onPicture: Boolean) {
    RoundButton(
        glyph = Glyph.LightFloor,
        description = light.description,
        onTap = light.onToggle,
        tone =
        when {
            light.isOn -> RoundTone.On
            onPicture -> RoundTone.PhotoDark
            else -> RoundTone.Raised
        },
        size = Sizes.tileAction,
        isPending = light.isPending,
    )
}

// The tone of what stands at a room's top end where it has no accent: dark glass on its [picture], else raised off the
// face of a room without one.
private fun cardTone(picture: ImageBitmap?): RoundTone = if (picture != null) RoundTone.PhotoDark else RoundTone.Raised

// Where a card's and a tile's picture starts to darken, as a share of its height from the top: high up, so that the
// picture eases into the dark its words stand on rather than meeting it at a line.
private const val CARD_SCRIM = 0.12f
private const val TILE_SCRIM = 0.08f
