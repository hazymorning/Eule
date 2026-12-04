package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.edit.BundleScreen
import io.github.hazymorning.zuhause.edit.BundlesScreen
import io.github.hazymorning.zuhause.edit.bundleEditUiState
import io.github.hazymorning.zuhause.edit.bundlesUiState
import io.github.hazymorning.zuhause.edit.cardEditPage
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Control
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord
import io.github.hazymorning.zuhause.media.MusicScreen
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.room.RoomScreen
import io.github.hazymorning.zuhause.room.roomUiState
import io.github.hazymorning.zuhause.sheet.EditPlace
import io.github.hazymorning.zuhause.sheet.SheetKey

// The live home's TV with the speaker in its room, apart as the server shows them and bundled into one: the TV's room,
// the remote on it and Music each way, the TV's card in edit mode with the bundle, and the bundles pages.
val bundleSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "bundle",
            states =
            mapOf(
                "roomApart" to { home: Home? -> BundleRoom(appState(checkNotNull(home))) },
                "room" to { home: Home? -> BundleRoom(bundled(checkNotNull(home))) },
                "remoteApart" to { home: Home? -> BundleRemote(appState(checkNotNull(home))) },
                "remote" to { home: Home? -> BundleRemote(bundled(checkNotNull(home))) },
                "musicApart" to { home: Home? -> BundleMusic(appState(checkNotNull(home))) },
                "music" to { home: Home? -> BundleMusic(bundled(checkNotNull(home))) },
            ),
        ),
        Specimen(
            name = "bundleEdit",
            states =
            mapOf(
                "apart" to { home: Home? -> BundleEdit(appState(checkNotNull(home))) },
                "bundled" to { home: Home? -> BundleEdit(bundled(checkNotNull(home))) },
            ),
            tall = true,
            sheets = setOf("apart", "bundled"),
        ),
        Specimen(
            name = "bundles",
            states =
            mapOf(
                "list" to { home: Home? -> BundlesList(appState(checkNotNull(home))) },
                "listBundled" to { home: Home? -> BundlesList(bundled(checkNotNull(home))) },
                "page" to { home: Home? -> BundlePage(bundled(checkNotNull(home))) },
            ),
            tall = true,
        ),
    )

// The TV and the speaker the home has in its room, else its first speaker.
private fun Home.pair(): Pair<Control, Control> {
    val players = controls.values.filter { it.cardType == CardType.Media && !it.isAuxiliary }
    val isTv = { control: Control -> control.kind == ControlKind.Tv || control.remote != null }
    val roomOf = { control: Control -> control.room ?: devices.find { it.id == control.device }?.room }
    val tv = players.first(isTv)
    val speakers = players.filterNot(isTv)
    return tv to (speakers.find { roomOf(it) == roomOf(tv) } ?: speakers.first())
}

@Composable
private fun bundled(home: Home): AppState {
    val changes =
        remember(home) {
            val (tv, speaker) = home.pair()
            val bundle = PlayerBundle(main = tv.id, members = listOf(tv.id, speaker.id))
            LayoutChangeRecord(changes = listOf(LayoutChange.Bundle(bundle)))
        }
    return appState(home, changes)
}

@Composable
private fun BundleRoom(state: AppState) {
    val tv = checkNotNull(state.home).pair().first.id
    val rooms = checkNotNull(state.layout).rooms
    val room = rooms.first { room -> room.groups.any { group -> group.cards.any { it.mainControl == tv } } }
    Shell(state, tab = null) { padding ->
        RoomScreen(
            state = checkNotNull(roomUiState(state, room.id)),
            onBack = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

@Composable
private fun BundleRemote(state: AppState) {
    val tv = checkNotNull(state.home).pair().first.id
    Shell(state, Tab.Remote) { padding ->
        RemoteScreen(
            state = remoteUiState(players(state), tv),
            onPick = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

@Composable
private fun BundleMusic(state: AppState) {
    Shell(state, Tab.Music) { padding ->
        MusicScreen(state = musicUiState(players(state)), onSend = { _, _, _ -> }, contentPadding = padding)
    }
}

@Composable
private fun BundleEdit(state: AppState) {
    val tv = checkNotNull(state.home).pair().first.id
    val cards = checkNotNull(state.layout).rooms.flatMap { room -> room.groups.flatMap { it.cards } }
    val card = cards.first { it.mainControl == tv }
    val app = remember(state) { App().apply { reduce { state } } }
    val key = SheetKey.EditCard(card.key, EditPlace.Room)
    val shown = checkNotNull(cardEditPage(app, key, onDone = {}, onOpenBundle = {}))
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(title = shown.title, subtitle = shown.subtitle, onClose = {}) { shown.content(this) }
        }
    }
}

@Composable
private fun BundlesList(state: AppState) {
    ZuhauseTheme {
        BundlesScreen(
            state = bundlesUiState(state),
            onBack = {},
            onBundle = {},
            onBundleAll = {},
            onOpen = {},
            contentPadding = PaddingValues(),
        )
    }
}

@Composable
private fun BundlePage(state: AppState) {
    val tv = checkNotNull(state.home).pair().first.id
    ZuhauseTheme {
        BundleScreen(
            state = checkNotNull(bundleEditUiState(state, tv)),
            onBack = {},
            onToggle = {},
            onRole = { _, _ -> },
            onDissolve = {},
            contentPadding = PaddingValues(),
        )
    }
}
