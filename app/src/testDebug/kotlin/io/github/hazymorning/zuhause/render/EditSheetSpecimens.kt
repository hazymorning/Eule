package io.github.hazymorning.zuhause.render

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.EditPage
import io.github.hazymorning.zuhause.edit.addPage
import io.github.hazymorning.zuhause.edit.cardEditPage
import io.github.hazymorning.zuhause.edit.leaveEditPage
import io.github.hazymorning.zuhause.edit.lightsRoomEditPage
import io.github.hazymorning.zuhause.edit.newRoomPage
import io.github.hazymorning.zuhause.edit.newSectionPage
import io.github.hazymorning.zuhause.edit.playerEditPage
import io.github.hazymorning.zuhause.edit.resetPage
import io.github.hazymorning.zuhause.edit.sectionEditPage
import io.github.hazymorning.zuhause.edit.tabGlyphPage
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.home.shownCards
import io.github.hazymorning.zuhause.home.shownRooms
import io.github.hazymorning.zuhause.layout.Container
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutKey
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.setFavourite
import io.github.hazymorning.zuhause.lights.lightsUiState
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.rememberSheets
import io.github.hazymorning.zuhause.tabs

// The sheets of edit mode on the live home, each whole in its frame as the other sheets: the first favourite's, the
// first card's of the room with the most cards, the last speaker's in Music, a section's, Home's forecast's, the one
// that makes a section in that room, a room's on Lights, the one that makes a room, the one that resets the room with
// the most cards and the glyphs of the menu's second place; then
// the lists behind Add: Home's, with a favourite and a room taken off, a room's, with a card taken off
// its page, Lights', Music's, the remote's and the bottom menu's; last the question whether to keep what changed, as
// edit mode ends without Done. A bare app, never started, holds the state and sends nothing.
val editSheetSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "editSheet",
            states =
            mapOf(
                "favourite" to { home: Home? -> FavouritePage(appState(checkNotNull(home))) },
                "card" to { home: Home? -> CardPage(appState(checkNotNull(home))) },
                "speaker" to { home: Home? -> SpeakerPage(appState(checkNotNull(home))) },
                "section" to { home: Home? -> SectionPage(appState(checkNotNull(home))) },
                "forecast" to { home: Home? -> ForecastPage(appState(checkNotNull(home))) },
                "newSection" to { home: Home? -> NewSectionPage(appState(checkNotNull(home))) },
                "lightsRoom" to { home: Home? -> LightsRoomPage(appState(checkNotNull(home))) },
                "newRoom" to { home: Home? -> NewRoomPage(appState(checkNotNull(home))) },
                "reset" to { home: Home? -> Page(appState(checkNotNull(home))) { app -> fullestRoomReset(app) } },
                "tabGlyph" to { home: Home? -> TabGlyphPage(appState(checkNotNull(home))) },
                "addHome" to { home: Home? -> AddHomePage(appState(checkNotNull(home))) },
                "addRoom" to { home: Home? -> AddRoomPage(appState(checkNotNull(home))) },
                "addLights" to { home: Home? -> AddPage(appState(checkNotNull(home)), AddPlace.Lights) },
                "addMusic" to { home: Home? -> AddPage(appState(checkNotNull(home)), AddPlace.Music) },
                "addRemote" to { home: Home? -> AddPage(appState(checkNotNull(home)), AddPlace.Remote) },
                "menu" to { home: Home? -> AddPage(appState(checkNotNull(home)), AddPlace.Menu) },
                "leave" to { home: Home? -> Page(appState(checkNotNull(home))) { app -> leavePage(app) } },
            ),
            tall = true,
            sheets =
            setOf(
                "favourite", "card", "speaker", "section", "forecast", "newSection", "lightsRoom", "newRoom",
                "reset", "tabGlyph", "addHome", "addRoom", "addLights", "addMusic", "addRemote", "menu", "leave",
            ),
        ),
    )

@Composable
private fun FavouritePage(state: AppState) {
    val card = checkNotNull(state.layout).favourites.first().key
    Page(state) { app ->
        cardEditPage(app, SheetKey.EditCard(card, EditPlace.Favourites), onDone = {}, pages = noPages)
    }
}

@Composable
private fun CardPage(state: AppState) {
    val card = state.fullestRoom().shownCards().first().key
    Page(state) { app -> cardEditPage(app, SheetKey.EditCard(card, EditPlace.Room), onDone = {}, pages = noPages) }
}

@Composable
private fun SpeakerPage(state: AppState) {
    val speaker = players(state).last { !it.isTv }.id
    Page(state) { app ->
        playerEditPage(app, SheetKey.EditPlayer(speaker, EditPlace.Music), onDone = {}, pages = noPages)
    }
}

@Composable
private fun SectionPage(state: AppState) {
    val room = state.fullestRoom()
    val group = checkNotNull(roomUiState(state, room.id)).sections.first().group
    val sheets = rememberSheets()
    Page(state) { app -> sectionEditPage(app, sheets, SheetKey.EditSection(Section.Group(group)), onDone = {}) }
}

@Composable
private fun ForecastPage(state: AppState) {
    val sheets = rememberSheets()
    Page(state) { app -> sectionEditPage(app, sheets, SheetKey.EditSection(Section.Weather), onDone = {}) }
}

@Composable
private fun NewSectionPage(state: AppState) {
    val room = state.fullestRoom().id
    val sheets = rememberSheets()
    Page(state) { app -> newSectionPage(app, sheets, SheetKey.NewSection(room)) }
}

@Composable
private fun NewRoomPage(state: AppState) {
    val sheets = rememberSheets()
    Page(state) { app -> newRoomPage(app, sheets) }
}

@Composable
private fun TabGlyphPage(state: AppState) {
    val tab = state.tabs[1].key
    Page(state) { app -> tabGlyphPage(app, SheetKey.TabGlyph(tab), onDone = {}) }
}

@Composable
private fun LightsRoomPage(state: AppState) {
    val room = lightsUiState(state).rooms.first().summary.id
    Page(state) { app -> lightsRoomEditPage(app, SheetKey.EditLightsRoom(room), onDone = {}) }
}

// Home's list with a favourite taken out and a room taken off Home, which lead it. Only the two rooms with the
// fewest cards show anywhere, so that the list fits the render.
@Composable
private fun AddHomePage(live: AppState) {
    val state =
        live.edited { layout ->
            val taken =
                layout.favourites.firstOrNull()?.let { favourite ->
                    checkNotNull(live.generated).setFavourite(live.changes.changes, favourite.key, isFavourite = false)
                }
            val rooms = layout.shownRooms().sortedBy { it.shownCards().size }
            val hidden = rooms.drop(2).map { LayoutChange.Hide(LayoutKey.Room(it.id)) }
            val offHome = rooms.take(1).map { LayoutChange.HideIn(LayoutKey.Room(it.id), Container.Home) }
            taken.orEmpty() + hidden + offHome
        }
    AddPage(state, AddPlace.Home)
}

// A room's list with its last card taken off its page.
@Composable
private fun AddRoomPage(live: AppState) {
    val room = live.fullestRoom()
    val state =
        live.edited {
            listOf(LayoutChange.HideIn(LayoutKey.Card(room.shownCards().last().key), Container.InRoom(room.id)))
        }
    AddPage(state, AddPlace.Room(room.id))
}

@Composable
private fun AddPage(state: AppState, place: AddPlace) {
    val sheets = rememberSheets()
    Page(state) { app -> addPage(app, sheets, SheetKey.Add(place)) }
}

@Composable
private fun leavePage(app: App): EditPage = leaveEditPage(app, SheetKey.LeaveEdit(), onDone = {})

@Composable
private fun fullestRoomReset(app: App): EditPage {
    val room by app.state.collectUiState { it.fullestRoom().id }
    return resetPage(app, room = room, onDone = {})
}

private fun AppState.fullestRoom() = checkNotNull(layout).shownRooms().maxBy { it.shownCards().size }

@Composable
private fun Page(state: AppState, page: @Composable (App) -> EditPage?) {
    val app = rememberBareApp(state)
    val shown = checkNotNull(page(app)) { "No such sheet in this home" }
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(
                title = shown.title,
                glyph = shown.glyph,
                subtitle = shown.subtitle,
                foot = shown.foot,
            ) { shown.content(this) }
        }
    }
}
