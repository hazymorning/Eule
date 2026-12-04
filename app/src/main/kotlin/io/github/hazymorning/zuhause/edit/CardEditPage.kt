package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card in edit mode: its name, its size in a room (small, or across the row), the room it is in, whether it is
 * among the favourites, for a player the players it shows as one with, and last whether it shows where it was tapped.
 * Each change applies at once; hiding or showing it ends with [onDone]. Null once the card is gone.
 */
@Composable
internal fun cardEditPage(
    app: App,
    key: SheetKey.EditCard,
    onDone: () -> Unit,
    onOpenBundle: (ControlId) -> Unit,
): EditPage? {
    val state by app.state.collectUiState { cardEditUiState(it, key.card, key.place) }
    val shown = state ?: return null
    val more = stringResource(R.string.room_more_name)
    val room = shown.rooms.find { it.id == shown.card.room }
    return EditPage(title = shown.name, subtitle = room?.let { it.name ?: more }) {
        CardEdit(app = app, shown = shown, place = key.place, more = more, onDone = onDone, onOpenBundle = onOpenBundle)
    }
}

// Among the favourites a card has neither a size nor the favourite switch: its last button takes it out of them.
@Composable
private fun CardEdit(
    app: App,
    shown: CardEditUiState,
    place: EditPlace,
    more: String,
    onDone: () -> Unit,
    onOpenBundle: (ControlId) -> Unit,
) {
    val card = shown.card
    val isFavourites = place == EditPlace.Favourites
    val isPlayer = place == EditPlace.Music || place == EditPlace.Remote
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Field(stringResource(R.string.edit_name)) {
            NameField(name = shown.name, automatic = shown.automaticName) { app.rename(LayoutKey.Card(card.key), it) }
        }
        if (!isFavourites) SizeField(card) { app.resize(card.key, it) }
        Field(stringResource(R.string.edit_room)) {
            RoomChoices(rooms = shown.rooms, selected = card.room, more = more) { app.moveToRoom(card.key, it) }
        }
        if (!isFavourites) {
            SwitchBar(
                label = stringResource(R.string.edit_favourite),
                isOn = shown.isFavourite,
                onToggle = { app.setFavourite(card.key, it) },
            )
        }
        if (card.cardType == CardType.Media) BundleLink(app = app, main = card.mainControl, onOpen = onOpenBundle)
        ShownButton(
            place = place,
            isShown = shown.isShownHere,
            onChange = { isShown ->
                val subject = if (isPlayer) LayoutKey.Player(card.mainControl) else LayoutKey.Card(card.key)
                app.setShownAt(place, subject, isShown)
            },
            onDone = onDone,
        )
    }
}

// The sizes with a look of their own for the card's type: small, two to a row, or wide, across it; a speaker's or
// TV's player card also large, with its volume. A size without a look of its own shows as wide.
@Composable
private fun SizeField(card: CardLayout, onResize: (CardSize) -> Unit) {
    val looks = if (card.cardType == CardType.Media) CardSize.entries else listOf(CardSize.Small, CardSize.Wide)
    val sizes = looks.filter { it in card.allowedSizes }
    val names =
        mapOf(
            CardSize.Small to stringResource(R.string.edit_size_small),
            CardSize.Wide to stringResource(R.string.edit_size_wide),
            CardSize.Large to stringResource(R.string.edit_size_large),
        )
    if (sizes.size < looks.size) return
    Field(stringResource(R.string.edit_size)) {
        Tabs(
            options = sizes.map(names::getValue),
            selected = sizes.indexOf(card.size).takeIf { it >= 0 } ?: sizes.indexOf(CardSize.Wide),
            onSelect = { onResize(sizes[it]) },
        )
    }
}
