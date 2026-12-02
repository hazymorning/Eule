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
import androidx.compose.ui.unit.Dp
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
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A room in Home's carousel: its [picture] or [tone], the [name] and [summary] at the foot and the
 * room's [light] switch beside them. Give it 80 % of the screen width so the next room peeks in. In
 * edit mode ([isEditing]) the grip stands where the switch was.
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
    RoomFace(
        name = name,
        summary = summary,
        tone = tone,
        picture = picture,
        light = light,
        onTap = onTap,
        isTile = false,
        isEditing = isEditing,
        modifier = modifier,
    )
}

/** A room in the grid of all rooms: the carousel card, smaller, two to a row; [isEditing] as the card's. */
@Composable
public fun RoomTile(
    name: String,
    summary: String,
    tone: RoomTone,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    light: RoomLight? = null,
    isEditing: Boolean = false,
) {
    RoomFace(
        name = name,
        summary = summary,
        tone = tone,
        picture = picture,
        light = light,
        onTap = onTap,
        isTile = true,
        isEditing = isEditing,
        modifier = modifier,
    )
}

// A card keeps the light switch beside the name, as the reference has it; a tile is too narrow for
// that and puts it in the top corner so the name gets the full width.
@Composable
private fun RoomFace(
    name: String,
    summary: String,
    tone: RoomTone,
    picture: ImageBitmap?,
    light: RoomLight?,
    onTap: () -> Unit,
    isTile: Boolean,
    isEditing: Boolean,
    modifier: Modifier,
) {
    // In edit mode the grip stands where the switch is, also in a room without lights.
    val switch: @Composable () -> Unit = {
        GripOr(isEditing = isEditing, grip = { EditGrip(size = gripSize(isTile), isOnPicture = picture != null) }) {
            if (light != null) LightSwitch(light = light, onPicture = picture != null, isTile = isTile)
        }
    }
    Box(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = if (isTile) Sizes.roomTile else Sizes.roomCard)
            .tappable(onTap = onTap)
            .clip(RoundedCornerShape(Radii.hero)),
    ) {
        RoomBackdrop(picture = picture, tone = tone)
        if (isTile) Box(modifier = Modifier.align(Alignment.TopEnd).padding(Spacing.cardCompact)) { switch() }
        Row(
            modifier =
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(if (isTile) Spacing.cardCompact else Spacing.card),
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
        ) {
            RoomName(
                name = name,
                summary = summary,
                onPicture = picture != null,
                isTile = isTile,
                modifier = Modifier.weight(1f),
            )
            if (!isTile) switch()
        }
    }
}

@Composable
private fun RoomName(name: String, summary: String, onPicture: Boolean, isTile: Boolean, modifier: Modifier) {
    val ink = roomInk(onPicture = onPicture)
    Column(modifier = modifier) {
        Text(
            text = name,
            style = ink.style(if (isTile) Zuhause.type.tile else Zuhause.type.title),
            colour = ink.strong,
            maxLines = 2,
        )
        Text(text = summary, style = ink.style(Zuhause.type.small), colour = ink.muted, maxLines = 2)
    }
}

private fun gripSize(isTile: Boolean): Dp = if (isTile) Sizes.transport else Sizes.header

@Composable
private fun LightSwitch(light: RoomLight, onPicture: Boolean, isTile: Boolean) {
    RoundButton(
        glyph = Glyph.LightFloor,
        description = light.description,
        onTap = light.onToggle,
        tone =
        when {
            light.isOn -> RoundTone.On
            onPicture -> RoundTone.Photo
            else -> RoundTone.Off
        },
        size = if (isTile) Sizes.transport else Sizes.header,
        isPending = light.isPending,
    )
}
