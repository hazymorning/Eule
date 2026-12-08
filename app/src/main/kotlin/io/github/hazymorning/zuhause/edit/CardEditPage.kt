package io.github.hazymorning.zuhause.edit

import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.cardGlyphChoices
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.SwitchBar
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.features
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.layout.CardLayout
import io.github.hazymorning.zuhause.layout.CardSize
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.playerRows
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A card in edit mode, in two parts, each under the words that say where it holds, and every action a row as every
 * setting is. First what holds on the page it was tapped on alone: its size there, in its room or on Home, each page
 * keeping its own (small, or across the row), and taking it off that page. Then what holds everywhere, as the rows of
 * one block: its name, its symbol and its room, each unfolding under its row, whether it is among the favourites, for
 * a player the players it shows as one with, and last hiding it everywhere. Each change applies at once; taking the
 * card off or hiding it ends with [onDone]. Null once the card is gone.
 */
@Composable
internal fun cardEditPage(app: App, key: SheetKey.EditCard, onDone: () -> Unit, pages: Pages): EditPage? {
    val state by app.state.collectUiState { cardEditUiState(it, key.card) }
    val shown = state ?: return null
    val more = stringResource(R.string.room_more_name)
    val room = shown.rooms.find { it.id == shown.card.room }
    return EditPage(title = shown.name, subtitle = room?.let { it.name ?: more }) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.group)) {
            OnPage(app = app, shown = shown, place = key.place, onDone = onDone)
            Everywhere(app = app, shown = shown, place = key.place, more = more, pages = pages, onDone = onDone)
        }
    }
}

// What holds on the page the card was tapped on: a size has a look in a room and on Home alone. Music lists a card's
// player rather than the card.
@Composable
private fun OnPage(app: App, shown: CardEditUiState, place: EditPlace, onDone: () -> Unit) {
    val card = shown.card
    val subject = if (place == EditPlace.Music) LayoutKey.Player(card.mainControl) else LayoutKey.Card(card.key)
    OnThisPage {
        when (place) {
            EditPlace.Room -> SizeTabs(card = card, size = card.size) { app.resize(card.key, it) }
            EditPlace.Favourites, is EditPlace.Own -> {
                SizeTabs(card = card, size = card.homeSize) { app.resize(card.key, it, view = Container.HomeSections) }
            }

            EditPlace.Lights, EditPlace.Music, EditPlace.Remote -> Unit
        }
        RemoveRow(onRemove = { app.takeOff(place, subject) }, onDone = onDone)
    }
}

// What holds everywhere, as rows of one block: the name, the symbol and the room each unfold what changes them under
// their row, one at a time; among the favourites the card is one already, and taking it off that page ends that. A
// player's card adds what the blocks offer for it ([playerRows]). The last row hides the card everywhere, which ends
// with [onDone].
@Composable
private fun Everywhere(
    app: App,
    shown: CardEditUiState,
    place: EditPlace,
    more: String,
    pages: Pages,
    onDone: () -> Unit,
) {
    val card = shown.card
    val blocks = if (card.cardType == CardType.Media) features.playerRows(app, pages, card.mainControl) else emptyList()
    var open by rememberSaveable { mutableStateOf<Part?>(null) }
    val toggle = { part: Part -> open = part.takeIf { it != open } }
    val rows =
        buildList<@Composable () -> Unit> {
            add {
                Unfolding(R.string.edit_name, isOpen = open == Part.Name, onToggle = { toggle(Part.Name) }) {
                    NameField(name = shown.name, automatic = shown.automaticName) {
                        app.rename(LayoutKey.Card(card.key), it)
                    }
                }
            }
            add {
                Unfolding(R.string.edit_glyph, isOpen = open == Part.Glyph, onToggle = { toggle(Part.Glyph) }) {
                    // The card's own glyph leads the choice, and choosing it brings it back.
                    GlyphChoice(
                        glyphs = (listOf(shown.ownGlyph) + cardGlyphChoices).distinct(),
                        selected = shown.glyph,
                        onSelect = { glyph -> app.setGlyph(card.key, glyph.takeIf { it != shown.ownGlyph }) },
                    )
                }
            }
            add {
                Unfolding(R.string.edit_room, isOpen = open == Part.Room, onToggle = { toggle(Part.Room) }) {
                    RoomChoices(rooms = shown.rooms, selected = card.room, more = more) { app.moveToRoom(card.key, it) }
                }
            }
            if (place != EditPlace.Favourites) {
                add {
                    SwitchBar(
                        label = stringResource(R.string.edit_favourite),
                        isOn = shown.isFavourite,
                        onToggle = { app.setFavourite(card.key, it) },
                    )
                }
            }
            addAll(blocks)
            add {
                ListRow(
                    title = stringResource(R.string.edit_hide_everywhere),
                    isPlain = true,
                    onTap = {
                        app.setShown(LayoutKey.Card(card.key), isShown = false)
                        onDone()
                    },
                )
            }
        }
    Labelled(stringResource(R.string.edit_everywhere)) { SettingsGroup(rows = rows) }
}

// The parts of what holds everywhere that unfold under their rows.
private enum class Part { Name, Glyph, Room }

// A row, named by [title], that unfolds [content] under itself, and folds it away again: its chevron says which.
@Composable
private fun Unfolding(
    @StringRes title: Int,
    isOpen: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column {
        ListRow(
            title = stringResource(title),
            mark = if (isOpen) RowMark.Folds else RowMark.Unfolds,
            onTap = onToggle,
            isPlain = true,
        )
        AnimatedVisibility(
            visible = isOpen,
            enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            Box(Modifier.padding(bottom = Spacing.row)) { content() }
        }
    }
}

// The sizes with a look of their own for the card's type, the card being in [size]: small, two to a row, or wide,
// across it; a speaker's or TV's player card also large, with its volume. A size without a look of its own shows as
// wide.
@Composable
private fun SizeTabs(card: CardLayout, size: CardSize, onResize: (CardSize) -> Unit) {
    val looks = if (card.cardType == CardType.Media) CardSize.entries else listOf(CardSize.Small, CardSize.Wide)
    val sizes = looks.filter { it in card.allowedSizes }
    val names =
        mapOf(
            CardSize.Small to stringResource(R.string.edit_size_small),
            CardSize.Wide to stringResource(R.string.edit_size_wide),
            CardSize.Large to stringResource(R.string.edit_size_large),
        )
    if (sizes.size < looks.size) return
    Tabs(
        options = sizes.map(names::getValue),
        selected = sizes.indexOf(size).takeIf { it >= 0 } ?: sizes.indexOf(CardSize.Wide),
        onSelect = { onResize(sizes[it]) },
    )
}
