package io.github.hazymorning.zuhause.design.room

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.card.CardEnd
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.grownWidth
import io.github.hazymorning.zuhause.design.card.tileHeight
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords
import io.github.hazymorning.zuhause.design.theme.raisedShadow
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * A room's card in Home's row of rooms, as wide as [roomCardWidth] and as tall as [roomCardHeight]: its picture,
 * calmed and darkened towards its foot, or the face of a room without one, which while the room's lights are on
 * ([isActive]) is the accent dimmed to a face, raised in the light theme, as a device card's that is on; and its [name]
 * and [summary] in the lower corner, each on one line, the summary in a second ink as a tile's state is. Its words
 * stand as far in from its edges as the card is large ([roomInset]). A tap opens the room. In edit mode ([isEditing])
 * the grip stands at its top end, where a device card's does.
 */
@Composable
public fun RoomCard(
    name: String,
    summary: String,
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
        RoomInset(
            end = { RoomEnd(isEditing = isEditing, onPicture = picture != null) },
            words = {
                RoomName(
                    name = name,
                    summary = summary,
                    onPicture = picture != null,
                    isTile = false,
                    modifier = Modifier.endingOnWords(),
                )
            },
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
 * The width of a room's card in Home's row of rooms on a page of [columns]: [Columns.room] at font scale 1, and wider
 * as its words grow at a larger one ([grownWidth]), as its height grows with them ([roomCardHeight]).
 */
@Composable
public fun roomCardWidth(columns: Columns): Dp = columns.grownWidth(columns.room)

/**
 * A room's tile in Home's rooms grid, as tall as a device's tile, so that a grid of rooms and the favourites under it
 * keep one line: its picture or the face of a room without one, the accent dimmed to a face while its lights are on
 * ([isActive]), and its [name] and [summary] at the foot, each on one line. A tap opens the room. In edit mode
 * ([isEditing]) the grip stands at its top end, where a device tile's does.
 */
@Composable
public fun RoomTile(
    name: String,
    summary: String,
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
        RoomInset(
            end = { RoomEnd(isEditing = isEditing, onPicture = picture != null) },
            words = {
                RoomName(name = name, summary = summary, onPicture = picture != null, isTile = true, modifier = Modifier)
            },
        )
    }
}

/**
 * How far a room's card or tile keeps what it holds in from its edges, by the length of its shorter side [side]: as far
 * as a device's tile does ([Spacing.inset]) at a tile's size ([Sizes.tile]), and in proportion further on a larger
 * card, so that the words of a large card do not crowd its corner, yet at most half as far again, so that they stand
 * only a little further in than a tile's.
 */
public fun roomInset(side: Dp): Dp =
    (Spacing.inset * (side / Sizes.tile)).coerceIn(Spacing.inset, Spacing.inset * MOST_INSET)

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

// What a room's card holds, as far in from its edges as [roomInset] says for its size, measured as it is laid out: the
// [end], the grip in edit mode, at its top end, and the [words] in its lower corner, as wide as the card leaves them.
@Composable
private fun RoomInset(end: @Composable () -> Unit, words: @Composable () -> Unit) {
    Layout(contents = listOf(end, words), modifier = Modifier.fillMaxSize()) { (ends, texts), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val inset = roomInset(min(width, height).toDp()).toPx().roundToInt()
        val room = (width - inset * 2).coerceAtLeast(0)
        val shownEnd = ends.firstOrNull()?.measure(Constraints(maxWidth = room))
        val gap = Spacing.related.roundToPx()
        // The words keep under the line a device card's icon stands on, whether the grip is there or not.
        val band = Sizes.iconBox.roundToPx()
        val wordsRoom = (height - inset * 2 - band - gap).coerceAtLeast(0)
        val shownWords = texts.first().measure(Constraints(maxWidth = room, maxHeight = wordsRoom))
        layout(width, height) {
            shownEnd?.place(width - inset - shownEnd.width, inset)
            shownWords.place(inset, height - inset - shownWords.height)
        }
    }
}

// The grip in a room's top end corner in edit mode, in the box a device card's stands in ([CardEnd]); outside edit mode
// nothing, as the whole card opens the room.
@Composable
private fun RoomEnd(isEditing: Boolean, onPicture: Boolean) {
    GripOr(
        isEditing = isEditing,
        grip = { CardEnd { EditGrip(tone = gripTone(onPicture), size = Sizes.tileAction) } },
        content = {},
    )
}

@Composable
private fun RoomName(name: String, summary: String, onPicture: Boolean, isTile: Boolean, modifier: Modifier) {
    val ink = roomInk(onPicture = onPicture)
    Column(modifier = modifier) {
        Text(
            text = name,
            style = if (isTile) Zuhause.type.heading else Zuhause.type.title,
            colour = ink.strong,
            maxLines = 1,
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

// The tone of the grip at a room's top end: dark glass on its picture, else raised off the face of a room without one.
private fun gripTone(onPicture: Boolean): RoundTone = if (onPicture) RoundTone.PhotoDark else RoundTone.Raised

// Where a card's and a tile's picture starts to darken, as a share of its height from the top: high up, so that the
// picture eases into the dark its words stand on rather than meeting it at a line.
private const val CARD_SCRIM = 0.12f
private const val TILE_SCRIM = 0.08f

// How much further in than a tile's inset a room's words stand at most.
private const val MOST_INSET = 1.5f
