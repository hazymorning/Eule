package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.sheet.Pin
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.sheet.SheetShape
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.media.MusicScreen
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.PlayerCard
import io.github.hazymorning.zuhause.media.PlayerDetails
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.groupOf
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.players
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.media.startOrder

// Music, the remote for each TV, and the player's bar, cards and sheet on the live home. The sheet is drawn in place:
// Material's modal lives in a window of its own, which a render does not capture.
val mediaSpecimens: List<Specimen> =
    listOf(
        Specimen(name = "music", states = mapOf("connected" to { home: Home? -> Music(appState(checkNotNull(home))) })),
        Specimen(
            name = "remote",
            states =
            mapOf(
                "first" to { home: Home? -> Remote(appState(checkNotNull(home)), index = 0) },
                "second" to { home: Home? -> Remote(appState(checkNotNull(home)), index = 1) },
            ),
        ),
        Specimen(
            name = "player",
            states =
            mapOf(
                "cards" to { home: Home? -> Cards(players(checkNotNull(home))) },
                "sheet" to { home: Home? -> Sheet(players(checkNotNull(home)), showsGroup = false) },
                "group" to { home: Home? -> Sheet(players(checkNotNull(home)), showsGroup = true) },
            ),
            tall = true,
        ),
    )

@Composable
private fun players(home: Home): List<PlayerUiState> = players(appState(home))

private fun List<PlayerUiState>.order() = startOrder(previous = emptyList(), players = this)

@Composable
private fun Music(state: AppState) {
    val players = players(state)
    Shell(state, Tab.Music) { padding ->
        MusicScreen(
            state = musicUiState(players, players.order()),
            onBack = {},
            onSend = { _, _, _ -> },
            onOpenPlayer = {},
            contentPadding = padding,
        )
    }
}

@Composable
private fun Remote(state: AppState, index: Int) {
    val players = players(state)
    val tvs = players.filter { it.isTv }
    Shell(state, Tab.Remote) { padding ->
        RemoteScreen(
            state = remoteUiState(players, tvs.getOrNull(index)?.id),
            onBack = {},
            onPick = {},
            onSend = { _, _, _ -> },
            contentPadding = padding,
        )
    }
}

// Each player's card, then the bar of the one that started last.
@Composable
private fun Cards(players: List<PlayerUiState>) {
    ZuhauseTheme {
        Column(
            modifier = Modifier.fillMaxWidth().background(Zuhause.colours.canvas).padding(Spacing.page),
            verticalArrangement = Arrangement.spacedBy(Spacing.grid),
        ) {
            players.forEach { PlayerCard(player = it, onSend = { _, _, _ -> }, onOpen = {}) }
            PlayerBar(players = players, startOrder = players.order(), onSend = { _, _, _ -> }, onOpen = {})
        }
    }
}

@Composable
private fun Sheet(players: List<PlayerUiState>, showsGroup: Boolean) {
    val player = players.first { it.id == players.order().firstOrNull() || players.none { p -> p.isActive } }
    ZuhauseTheme {
        Column(Modifier.fillMaxWidth().background(Zuhause.colours.canvas).padding(top = Spacing.page)) {
            SheetFrame(
                title = player.name,
                subtitle = player.room,
                onClose = {},
                modifier = Modifier.background(Zuhause.colours.surface, SheetShape),
                pin = Pin(isPinned = false, onChange = {}),
            ) {
                PlayerDetails(
                    player = player,
                    group = groupOf(player, players),
                    showsGroup = showsGroup,
                    onShowGroup = {},
                    onSend = { _, _, _ -> },
                )
            }
        }
    }
}
