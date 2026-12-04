package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.EditPage
import io.github.hazymorning.zuhause.edit.cardEditPage
import io.github.hazymorning.zuhause.edit.playerEditPage
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

// The sheets a tap opens in edit mode on the live home, each whole in its frame as the other sheets: the first
// favourite's, the first card's of the room with the most cards, the first light's after it was hidden in Lights, and
// the last speaker's in Music. A bare app, never started, holds the state and sends nothing.
val editSheetSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "editSheet",
            states =
            mapOf(
                "favourite" to { home: Home? -> FavouritePage(appState(checkNotNull(home))) },
                "card" to { home: Home? -> CardPage(appState(checkNotNull(home))) },
                "hiddenLight" to { home: Home? -> HiddenLightPage(appState(checkNotNull(home))) },
                "speaker" to { home: Home? -> SpeakerPage(appState(checkNotNull(home))) },
            ),
            tall = true,
            sheets = setOf("favourite", "card", "hiddenLight", "speaker"),
        ),
    )

@Composable
private fun FavouritePage(state: AppState) {
    val card = checkNotNull(state.layout).favourites.first().key
    Page(state) { app ->
        cardEditPage(app, SheetKey.EditCard(card, EditPlace.Favourites), onDone = {}, onOpenBundle = {})
    }
}

@Composable
private fun CardPage(state: AppState) {
    val room = checkNotNull(state.layout).shownRooms().maxBy { it.shownCards().size }
    val card = room.shownCards().first().key
    Page(state) { app -> cardEditPage(app, SheetKey.EditCard(card, EditPlace.Room), onDone = {}, onOpenBundle = {}) }
}

@Composable
private fun HiddenLightPage(live: AppState) {
    val light =
        checkNotNull(live.layout).shownRooms().flatMap { it.shownCards() }.first { it.cardType == CardType.Light }.key
    val state = live.edited { listOf(LayoutChange.HideIn(LayoutKey.Card(light), Container.Lights)) }
    Page(state) { app -> cardEditPage(app, SheetKey.EditCard(light, EditPlace.Lights), onDone = {}, onOpenBundle = {}) }
}

@Composable
private fun SpeakerPage(state: AppState) {
    val speaker = players(state).last { !it.isTv }.id
    Page(state) { app ->
        playerEditPage(app, SheetKey.EditPlayer(speaker, EditPlace.Music), onDone = {}, onOpenBundle = {})
    }
}

@Composable
private fun Page(state: AppState, page: @Composable (App) -> EditPage?) {
    val app = remember(state) { App().apply { reduce { state } } }
    val shown = checkNotNull(page(app)) { "No such sheet in this home" }
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(title = shown.title, subtitle = shown.subtitle, onClose = {}) { shown.content(this) }
        }
    }
}
