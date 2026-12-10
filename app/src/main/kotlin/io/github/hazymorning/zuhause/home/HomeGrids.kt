package io.github.hazymorning.zuhause.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.card.Card
import io.github.hazymorning.zuhause.card.CardIcon
import io.github.hazymorning.zuhause.card.CardUiState
import io.github.hazymorning.zuhause.card.isWide
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.room.RoomCard
import io.github.hazymorning.zuhause.design.room.RoomTile
import io.github.hazymorning.zuhause.design.room.roomCardWidth
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HomeEdit
import io.github.hazymorning.zuhause.edit.SectionCards
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.layout.CardKey
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.isIcons
import io.github.hazymorning.zuhause.room.RoomSummary
import io.github.hazymorning.zuhause.room.rememberRoomPicture
import io.github.hazymorning.zuhause.room.roomLine
import io.github.hazymorning.zuhause.room.roomName

/**
 * Cards as Home shows them, each in the size it has there: in a grid of two to a row, a larger one across the row, or
 * in a row that scrolls sideways ([form]), every one a tile there; or, in a section of icons or buttons, three to a
 * row, each its icon over its name, without a card ([CardIcon]). In a grid of [isCompact] cards, as the favourites
 * are, every card lies on one line in half the row, its icon beside its name and state, or across the row where it is
 * wide, as the user may make any card there, or where half of it would leave the name too little room
 * ([Sizes.compactColumn]). In edit mode a long press or a grip moves one as [edit] says, and a tap opens its sheet.
 */
@Composable
internal fun HomeCards(
    cards: List<CardUiState>,
    form: SectionForm,
    columns: Columns,
    onSend: SendCommand,
    edit: GridEdit<CardKey>,
    modifier: Modifier = Modifier,
    isCompact: Boolean = false,
) {
    val byKey = cards.associateBy { it.key }
    SectionCards(
        form = form,
        items = cards.map { it.key },
        columns = columns,
        rowWidth = columns.column,
        edit = edit,
        modifier = modifier,
        isWide = { byKey[it]?.isWide == true },
        least = if (isCompact) Sizes.compactColumn else Sizes.tileColumn,
    ) { key, shown ->
        byKey[key]?.let { card ->
            if (shown.isIcons) {
                CardIcon(
                    card = card,
                    onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
                    hasFace = shown == SectionForm.Buttons,
                )
            } else {
                HomeCard(
                    card = card,
                    onSend = onSend,
                    isEditing = edit.isEditing,
                    isTile = shown == SectionForm.Row,
                    isCompact = isCompact && shown == SectionForm.Grid,
                )
            }
        }
    }
}

/**
 * The rooms in the [form] edit mode gave them: a row of cards ([roomCardWidth] wide), which scrolls sideways, or tiles
 * two to a row, each on the accent dimmed to a face while its lights are on; rooms are not shown as icons, so any other
 * form is the row. [byId] finds each.
 */
@Composable
internal fun RoomCards(
    rooms: List<RoomSummary>,
    byId: Map<RoomId, RoomSummary>,
    form: SectionForm,
    columns: Columns,
    onOpenRoom: (RoomId) -> Unit,
    edit: HomeEdit,
    scroll: DragScroll,
) {
    val more = stringResource(R.string.room_more_name)
    val isEditing = edit.isEditing
    SectionCards(
        form = if (form == SectionForm.Grid) form else SectionForm.Row,
        items = rooms.map { it.id },
        columns = columns,
        rowWidth = roomCardWidth(columns),
        edit =
        GridEdit(isEditing = isEditing, actions = edit.rooms, label = { byId[it]?.name ?: more }, scroll = scroll),
    ) { id, shown ->
        val room = byId[id] ?: return@SectionCards
        when (shown) {
            SectionForm.Grid -> {
                HomeTile(room = room, onOpenRoom = onOpenRoom, isEditing = isEditing)
            }

            SectionForm.Row, SectionForm.Icons, SectionForm.Buttons -> {
                RoomCard(
                    name = roomName(room),
                    summary = roomLine(room, withHumidity = false),
                    glyph = room.glyph,
                    onTap = { onOpenRoom(room.id) },
                    modifier = Modifier.testTag(TestTags.room(room.id.value)),
                    picture = rememberRoomPicture(room),
                    isActive = room.isLightOn,
                    isEditing = isEditing,
                )
            }
        }
    }
}

// A card on Home in its size there, a tile's scene as whole as a device's; in a row ([isTile]) every card is a tile,
// and a [isCompact] one lies on one line in half the row, unless it is wide: then it lies across the row as a wide card
// does anywhere, a player as the player card.
@Composable
private fun HomeCard(card: CardUiState, onSend: SendCommand, isEditing: Boolean, isTile: Boolean, isCompact: Boolean) {
    val isWide = card.isWide && !isTile
    Card(
        card = card,
        onSend = { command, isUse -> onSend(command, card.subjects, isUse) },
        isWide = isWide,
        isEditing = isEditing,
        isWholeTile = !isWide,
        isCompact = isCompact && !isWide,
    )
}

@Composable
private fun HomeTile(room: RoomSummary, onOpenRoom: (RoomId) -> Unit, isEditing: Boolean) {
    RoomTile(
        name = roomName(room),
        summary = roomLine(room, false),
        glyph = room.glyph,
        onTap = { onOpenRoom(room.id) },
        picture = rememberRoomPicture(room),
        isActive = room.isLightOn,
        isEditing = isEditing,
    )
}

