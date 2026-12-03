package io.github.hazymorning.zuhause.design.room

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.RoomTone
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A room's card in Home's carousel: its picture, darkened towards its foot, or its tone; its [name] and [summary] at
 * the foot, and the [light] switch beside them, white while the room's lights are on. A tap opens the room. In edit
 * mode ([isEditing]) the grip stands where the switch is.
 */
@Composable
public fun RoomCard(
    name: String,
    summary: String,
    tone: RoomTone,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    light: RoomLight? = null,
    isEditing: Boolean = false,
) {
    Box(
        modifier =
        modifier
            .heightIn(min = Sizes.roomCardHeight)
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(concentric(Radii.card))),
    ) {
        RoomBackdrop(picture = picture, tone = tone, scrimFrom = CARD_SCRIM)
        Row(
            modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth().padding(Spacing.inset),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.m),
        ) {
            RoomName(name = name, summary = summary, onPicture = picture != null, isTile = false, modifier = Modifier.weight(1f))
            GripOr(isEditing = isEditing, grip = { EditGrip(size = Sizes.button, isOnPicture = picture != null) }) {
                if (light != null) LightSwitch(light = light, onPicture = picture != null)
            }
        }
    }
}

/**
 * A room's tile in Home's rooms grid: its picture or tone and its [name] and [summary] at the foot. A tap opens the
 * room. In edit mode ([isEditing]) a grip stands at its top end.
 */
@Composable
public fun RoomTile(
    name: String,
    summary: String,
    tone: RoomTone,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    isEditing: Boolean = false,
) {
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.roomTile)
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(concentric(Radii.card))),
    ) {
        RoomBackdrop(picture = picture, tone = tone, scrimFrom = TILE_SCRIM)
        if (isEditing) {
            Box(Modifier.align(Alignment.TopEnd).padding(Spacing.m)) {
                EditGrip(size = Sizes.button, isOnPicture = picture != null)
            }
        }
        RoomName(
            name = name,
            summary = summary,
            onPicture = picture != null,
            isTile = true,
            modifier = Modifier.align(Alignment.BottomStart).padding(horizontal = Spacing.l, vertical = Spacing.m),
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
            modifier = Modifier.padding(top = Spacing.xxs),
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
            onPicture && light.isOn -> RoundTone.PhotoOn
            onPicture -> RoundTone.Photo
            light.isOn -> RoundTone.On
            else -> RoundTone.Off
        },
        size = Sizes.button,
        isPending = light.isPending,
    )
}

// Where a card's and a tile's picture starts to darken, as a share of its height from the top.
private const val CARD_SCRIM = 0.36f
private const val TILE_SCRIM = 0.32f
