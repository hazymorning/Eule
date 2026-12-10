package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.cardGlyphChoices
import io.github.hazymorning.zuhause.card.nameInRoom
import io.github.hazymorning.zuhause.card.roomBesides
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.Toggle
import io.github.hazymorning.zuhause.design.control.UnfoldsRow
import io.github.hazymorning.zuhause.design.settings.GlyphChoice
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetGap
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
 * A card in edit mode, under its own glyph, name and room, in two parts, each under the words that say where it holds.
 * First what holds on the page it was tapped on alone: its size there, in its room or on Home, each page keeping its
 * own (small, or across the row). Then what holds everywhere, as the rows of one group, each its name at the start and
 * what it holds at the end: its name, typed right in its row; its symbol and its room, each unfolding its choices under
 * its row; whether it is among the favourites, a switch; and for a player the players it shows as one with. At the
 * foot, in their words, taking it off this page and hiding it everywhere, each of which ends with [onDone]. Each change
 * applies at once. Null once the card is gone.
 */
@Composable
internal fun cardEditPage(app: App, key: SheetKey.EditCard, onDone: () -> Unit, pages: Pages): EditPage? {
    val state by app.state.collectUiState { cardEditUiState(it, key.card) }
    val shown = state ?: return null
    val card = shown.card
    val more = stringResource(R.string.room_more_name)
    val room = shown.rooms.find { it.id == card.room }
    val subject = if (key.place == EditPlace.Music) LayoutKey.Player(card.mainControl) else LayoutKey.Card(card.key)
    val remove = removeHere(onRemove = { app.takeOff(key.place, subject) }, onDone = onDone)
    val hide =
        SheetAction(stringResource(R.string.edit_hide), onTap = {
            app.setShown(LayoutKey.Card(card.key), isShown = false)
            onDone()
        })
    return EditPage(
        title = nameInRoom(shown.name, room?.name, LocalConfiguration.current.locales[0]),
        subtitle = room?.let { roomBesides(shown.name, it.name ?: more) },
        glyph = shown.glyph,
        actions = listOf(remove, hide),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(SheetGap)) {
            OnPage(app = app, shown = shown, place = key.place)
            Everywhere(app = app, shown = shown, place = key.place, more = more, pages = pages)
        }
    }
}

// What holds on the page the card was tapped on: a size has a look in a room and on Home alone, so that elsewhere,
// and for a card whose sizes have no look of their own, nothing shows here.
@Composable
private fun OnPage(app: App, shown: CardEditUiState, place: EditPlace) {
    val card = shown.card
    val sizes = sizesOf(card) ?: return
    when (place) {
        EditPlace.Room -> OnThisPage { SizeTabs(sizes = sizes, size = card.size) { app.resize(card.key, it) } }
        EditPlace.Favourites, is EditPlace.Own -> {
            OnThisPage {
                SizeTabs(sizes = sizes, size = card.homeSize) {
                    app.resize(card.key, it, view = Container.HomeSections)
                }
            }
        }

        EditPlace.Lights, EditPlace.Music, EditPlace.Remote -> Unit
    }
}

// What holds everywhere, as rows of one group: the name typed in its row; the symbol and the room each unfolding their
// choices under their row; among the favourites the card is one already, and taking it off that page ends that. A
// player's card adds what the blocks offer for it ([playerRows]).
@Composable
private fun Everywhere(app: App, shown: CardEditUiState, place: EditPlace, more: String, pages: Pages) {
    val card = shown.card
    val blocks = if (card.cardType == CardType.Media) features.playerRows(app, pages, card.mainControl) else emptyList()
    var isGlyphOpen by rememberSaveable { mutableStateOf(false) }
    val rows =
        buildList<@Composable () -> Unit> {
            add {
                val label = stringResource(R.string.edit_name)
                NameField(name = shown.name, automatic = shown.automaticName, label = label) {
                    app.rename(LayoutKey.Card(card.key), it)
                }
            }
            add {
                UnfoldsRow(
                    label = stringResource(R.string.edit_glyph),
                    isOpen = isGlyphOpen,
                    onToggle = { isGlyphOpen = !isGlyphOpen },
                    glyph = shown.glyph,
                ) {
                    // The card's own glyph leads the choice, and choosing it brings it back.
                    GlyphChoice(
                        glyphs = (listOf(shown.ownGlyph) + cardGlyphChoices).distinct(),
                        selected = shown.glyph,
                        onSelect = { glyph -> app.setGlyph(card.key, glyph.takeIf { it != shown.ownGlyph }) },
                    )
                }
            }
            add {
                DropdownRow(
                    label = stringResource(R.string.edit_room),
                    options = shown.rooms.map { it.name ?: more },
                    selected = shown.rooms.indexOfFirst { it.id == card.room }.takeIf { it >= 0 },
                    onSelect = { app.moveToRoom(card.key, shown.rooms[it].id) },
                )
            }
            if (place != EditPlace.Favourites) {
                add {
                    val label = stringResource(R.string.edit_favourite)
                    SettingsRow(label = label) {
                        Toggle(
                            isOn = shown.isFavourite,
                            onToggle = { app.setFavourite(card.key, !shown.isFavourite) },
                            description = label,
                        )
                    }
                }
            }
            addAll(blocks)
        }
    Labelled(stringResource(R.string.edit_everywhere)) { SettingsGroup(rows = rows) }
}

// The sizes with a look of their own for [card]'s type: small, two to a row, or wide, across it; a speaker's or TV's
// player card also large, with its volume. None where the card cannot take every one of them.
private fun sizesOf(card: CardLayout): List<CardSize>? {
    val looks = if (card.cardType == CardType.Media) CardSize.entries else listOf(CardSize.Small, CardSize.Wide)
    return looks.filter { it in card.allowedSizes }.takeIf { it.size == looks.size }
}

// The [sizes] as tabs, the card being in [size]; a size without a look of its own shows as wide.
@Composable
private fun SizeTabs(sizes: List<CardSize>, size: CardSize, onResize: (CardSize) -> Unit) {
    val names =
        mapOf(
            CardSize.Small to stringResource(R.string.edit_size_small),
            CardSize.Wide to stringResource(R.string.edit_size_wide),
            CardSize.Large to stringResource(R.string.edit_size_large),
        )
    Tabs(
        options = sizes.map(names::getValue),
        selected = sizes.indexOf(size).takeIf { it >= 0 } ?: sizes.indexOf(CardSize.Wide),
        onSelect = { onResize(sizes[it]) },
    )
}
