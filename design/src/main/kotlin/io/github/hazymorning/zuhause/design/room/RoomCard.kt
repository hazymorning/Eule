package io.github.hazymorning.zuhause.design.room

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.card.CardEnd
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.tileHeight
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedShadow
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A room's card in Home's row of rooms, as wide as [roomCardWidth] and as tall as [roomCardHeight]: its picture, a
 * quiet ground receded into the card's own face and the more towards its foot, bright under dark words in the light
 * theme and dark under light ones in the dark theme, or the face of a room without one, which while the room's lights
 * are on ([isActive]) is the accent dimmed to a face, raised in the light theme, as a device card's that is on; the
 * room's [glyph] in its top corner; and its [name] and [summary] at its foot, each on one line, the summary in a second
 * ink as a tile's state is. It holds them as a device's tile holds its icon and words, as large and as far in from its
 * edges ([RoomFront]). A tap opens the room. In edit mode ([isEditing]) the grip stands at its top end, where a device
 * card's does.
 */
@Composable
public fun RoomCard(
    name: String,
    summary: String,
    glyph: Glyph,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    isActive: Boolean = false,
    isEditing: Boolean = false,
) {
    RoomFace(
        picture = picture,
        isActive = isActive,
        scrimFrom = CARD_SCRIM,
        onTap = onTap,
        modifier = modifier.height(roomCardHeight()),
    ) {
        RoomFront(
            name = name,
            summary = summary,
            glyph = glyph,
            onPicture = picture != null,
            isActive = isActive,
            isEditing = isEditing,
        )
    }
}

/**
 * The height of a room's card in Home's row of rooms: a tile's at the phone's font scale ([tileHeight]), so that its
 * words have a tile's room at any scale, and [Sizes.roomCardRise] more, in which its picture shows the room.
 */
@Composable
public fun roomCardHeight(): Dp = tileHeight() + Sizes.roomCardRise

/**
 * The width of a room's card in Home's row of rooms on a page of [columns]: a column's, so that two rooms stand side
 * by side, each as wide as a favourite's card under the row where they lie two to a row, and the row keeps the page's
 * lines. At a large font scale the page has fewer columns ([Columns.perRow]), and a room's words keep their room.
 */
public fun roomCardWidth(columns: Columns): Dp = columns.column

/**
 * A room's tile in Home's rooms grid, as tall as a device's tile, so that a grid of rooms and the favourites under it
 * keep one line: its picture or the face of a room without one, the accent dimmed to a face while its lights are on
 * ([isActive]), its [glyph] in its top corner, and its [name] and [summary] at the foot, each on one line, as a
 * room's card holds them ([RoomFront]). A tap opens the room. In edit mode ([isEditing]) the grip stands at its top
 * end, where a device tile's does.
 */
@Composable
public fun RoomTile(
    name: String,
    summary: String,
    glyph: Glyph,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    picture: ImageBitmap? = null,
    isActive: Boolean = false,
    isEditing: Boolean = false,
) {
    RoomFace(
        picture = picture,
        isActive = isActive,
        scrimFrom = TILE_SCRIM,
        onTap = onTap,
        modifier = modifier.fillMaxWidth().height(tileHeight()),
    ) {
        RoomFront(
            name = name,
            summary = summary,
            glyph = glyph,
            onPicture = picture != null,
            isActive = isActive,
            isEditing = isEditing,
        )
    }
}

// A room's picture or face, raised while its lights are on in the light theme, tapped as one, with [content] over it.
@Composable
private fun RoomFace(
    picture: ImageBitmap?,
    isActive: Boolean,
    scrimFrom: Float,
    onTap: () -> Unit,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val shape = rounded(Radii.card)
    val isRaised = isActive && picture == null && !Zuhause.isOnSurface
    val raise by animateFloatAsState(if (isRaised) 1f else 0f, Motion.state(), label = "raise")
    Box(
        modifier =
        modifier
            .raisedShadow(raise = raise, shape = shape, lift = Lift.Card)
            .tappable(onTap = onTap)
            .clip(shape),
    ) {
        RoomBackdrop(picture = picture, scrimFrom = scrimFrom, isActive = isActive)
        Box(Modifier.fillMaxSize()) { content() }
    }
}

// What a room's card or tile holds, as a device's tile holds its own, as far in from its edges ([Spacing.inset]): its
// glyph in the box a device's icon stands in at its top start and, in edit mode, the grip at its top end, on one centre
// line, and its name over its summary at its foot, under that line.
@Composable
private fun RoomFront(
    name: String,
    summary: String,
    glyph: Glyph,
    onPicture: Boolean,
    isActive: Boolean,
    isEditing: Boolean,
) {
    Column(modifier = Modifier.fillMaxSize().padding(Spacing.inset)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            RoomGlyph(glyph = glyph, onPicture = onPicture, isActive = isActive)
            RoomEnd(isEditing = isEditing)
        }
        RoomName(
            name = name,
            summary = summary,
            modifier = Modifier.weight(1f).fillMaxWidth().padding(top = Spacing.related),
        )
    }
}

// The room's glyph in its top start corner, in the box a device card's icon stands in ([Sizes.iconBox]) and as large
// ([Sizes.cardGlyph]), without a face of its own: in the first ink on the room's picture, as its name, else in the
// accent while its lights are on and in the second ink while they are off, as a device's glyph is.
@Composable
private fun RoomGlyph(glyph: Glyph, onPicture: Boolean, isActive: Boolean) {
    val colours = Zuhause.colours
    val target =
        when {
            onPicture -> colours.textPrimary
            isActive -> colours.accent
            else -> colours.textSecondary
        }
    val ink by animateColorAsState(target, Motion.state(), label = "ink")
    Box(modifier = Modifier.size(Sizes.iconBox), contentAlignment = Alignment.Center) {
        GlyphIcon(glyph = glyph, tint = ink, size = Sizes.cardGlyph)
    }
}

// The grip in a room's top end corner in edit mode, in the box a device card's stands in ([CardEnd]); outside edit mode
// nothing, as the whole card opens the room.
@Composable
private fun RoomEnd(isEditing: Boolean) {
    GripOr(
        isEditing = isEditing,
        grip = { CardEnd { EditGrip(tone = gripTone, size = Sizes.tileAction) } },
        content = {},
    )
}

// The room's name over its summary at the foot of [modifier]'s room, in a device tile's styles and its gap between
// them: the name strong, the summary in a second ink, as a device's state.
@Composable
private fun RoomName(name: String, summary: String, modifier: Modifier) {
    val ink = roomInk()
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.line, Alignment.Bottom)) {
        Text(text = name, style = Zuhause.type.heading, colour = ink.strong, maxLines = 1)
        Text(text = summary, style = Zuhause.type.label, colour = ink.muted, maxLines = 1)
    }
}

// The tone of the grip at a room's top end: raised off the card's face, which its picture recedes into too.
private val gripTone: RoundTone = RoundTone.Raised

// Where a card's and a tile's picture starts to darken, as a share of its height from the top: high up, so that the
// picture eases into the dark its words stand on rather than meeting it at a line.
private const val CARD_SCRIM = 0.12f
private const val TILE_SCRIM = 0.08f
