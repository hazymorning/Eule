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
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card in edit mode: its name, its size in a room (small, or across the row), the room it is in, whether it is
 * among the favourites, and whether it shows. Each change applies at once; null once the card is gone.
 */
@Composable
internal fun cardEditPage(app: App, key: SheetKey.EditCard): EditPage? {
    val state by app.state.collectUiState { cardEditUiState(it, key.card) }
    val shown = state ?: return null
    val more = stringResource(R.string.room_more_name)
    val room = shown.rooms.find { it.id == shown.card.room }
    return EditPage(title = shown.name, subtitle = room?.let { it.name ?: more }) {
        CardEdit(app = app, shown = shown, hasSize = !key.isFavourite, more = more)
    }
}

@Composable
private fun CardEdit(app: App, shown: CardEditUiState, hasSize: Boolean, more: String) {
    val card = shown.card
    val subject = LayoutKey.Card(card.key)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.xl)) {
        Field(stringResource(R.string.edit_name)) {
            NameField(name = shown.name, automatic = shown.automaticName) { app.rename(subject, it) }
        }
        if (hasSize) SizeField(card) { app.resize(card.key, it) }
        Field(stringResource(R.string.edit_room)) {
            RoomChoices(rooms = shown.rooms, selected = card.room, more = more) { app.moveToRoom(card.key, it) }
        }
        SwitchBar(
            label = stringResource(R.string.edit_favourite),
            isOn = shown.isFavourite,
            onToggle = { app.setFavourite(card.key, it) },
            value = stringResource(if (shown.isFavourite) R.string.card_on else R.string.card_off),
        )
        WideButton(
            text = stringResource(if (card.isHidden) R.string.edit_show else R.string.edit_hide),
            onTap = { app.setShown(subject, isShown = card.isHidden) },
            isQuiet = true,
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
