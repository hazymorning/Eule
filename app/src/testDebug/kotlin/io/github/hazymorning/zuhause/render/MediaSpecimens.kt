package io.github.hazymorning.zuhause.render

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.sheet.SheetFrame
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.ZuhauseTheme
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.feature.players
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.media.LocalCovers
import io.github.hazymorning.zuhause.media.MusicScreen
import io.github.hazymorning.zuhause.media.PlayerBar
import io.github.hazymorning.zuhause.media.PlayerCard
import io.github.hazymorning.zuhause.media.PlayerDetails
import io.github.hazymorning.zuhause.media.RemoteScreen
import io.github.hazymorning.zuhause.media.SpeakersContent
import io.github.hazymorning.zuhause.media.allSpeakers
import io.github.hazymorning.zuhause.media.musicUiState
import io.github.hazymorning.zuhause.media.playAlongOf
import io.github.hazymorning.zuhause.media.playerActions
import io.github.hazymorning.zuhause.media.playerSubtitle
import io.github.hazymorning.zuhause.media.remoteUiState
import io.github.hazymorning.zuhause.media.startOrder
import io.github.hazymorning.zuhause.media.whatPlays

// Music, the sheet of its first music, the remote for each TV, and the player's bar, cards, a TV's sheet and the
// sheet of a speaker that plays nothing on the live home. Music shows its music in its own order, or with the music of
// the speaker it was opened on on top: the last one that plays some; "silent" shows it while nothing plays anywhere,
// "paused" its first music paused, and "tv" a TV that plays an app and tells no more of it: no cover, no one it is
// by, no time and no volume.
val mediaSpecimens: List<Specimen> =
    listOf(
        Specimen(
            name = "music",
            states =
            mapOf(
                "connected" to { home: Home? -> Music(appState(checkNotNull(home)), isOpened = false) },
                "opened" to { home: Home? -> Music(appState(checkNotNull(home)), isOpened = true) },
                "silent" to { home: Home? -> Music(appState(checkNotNull(home)), isOpened = false, isSilent = true) },
                "paused" to { home: Home? -> Music(appState(checkNotNull(home)), isOpened = false, isPaused = true) },
                "tv" to { home: Home? -> TvApp(appState(checkNotNull(home))) },
            ),
        ),
        Specimen(
            name = "speakers",
            states = mapOf("group" to { home: Home? -> Speakers(players(checkNotNull(home))) }),
            tall = true,
            sheets = setOf("group"),
        ),
        Specimen(
            name = "remote",
            states =
            mapOf(
                "first" to { home: Home? -> Remote(appState(checkNotNull(home)), index = 0) },
                "second" to { home: Home? -> Remote(appState(checkNotNull(home)), index = 1) },
                "scrolled" to { home: Home? -> Remote(appState(checkNotNull(home)), index = 0) },
            ),
            scrolls = mapOf("scrolled" to UNDER_HEAD),
        ),
        Specimen(
            name = "player",
            states =
            mapOf(
                "cards" to { home: Home? -> Cards(players(checkNotNull(home))) },
                "bar" to { home: Home? -> Bars(players(checkNotNull(home))) },
                "sheet" to { home: Home? -> Sheet(players(checkNotNull(home))) },
                "speaker" to { home: Home? -> SpeakerSheet(players(checkNotNull(home))) },
            ),
            tall = true,
            sheets = setOf("sheet", "speaker"),
        ),
    )

@Composable
private fun players(home: Home): List<PlayerUiState> = players(appState(home))

private fun List<PlayerUiState>.order() = startOrder(previous = emptyList(), players = this)

@Composable
private fun Music(state: AppState, isOpened: Boolean, isSilent: Boolean = false, isPaused: Boolean = false) {
    val players =
        players(state).map {
            when {
                isSilent -> it.silent()
                isPaused && it.isPlaying -> it.copy(media = it.media?.copy(phase = MediaPhase.Paused))
                else -> it
            }
        }
    val opened = players.lastOrNull { !it.isTv && it.isActive }?.id?.takeIf { isOpened }
    MusicOf(state = state, players = players, chosen = opened)
}

// A TV with a speaker in its bundle that plays an app, Music's only music: the app's name, and nothing more.
@Composable
private fun TvApp(state: AppState) {
    val players = players(state)
    val tv = players.first { it.isTv && it.media != null }
    val app =
        tv.copy(
            hasSpeaker = true,
            media =
            tv.media?.copy(
                phase = MediaPhase.Playing,
                title = null,
                artist = null,
                picture = null,
                source = APP,
                app = APP,
                volume = null,
                duration = null,
                position = null,
                group = emptyList(),
            ),
        )
    MusicOf(state = state, players = players.map { if (it.id == tv.id) app else it.silent() }, chosen = tv.id)
}

@Composable
private fun MusicOf(state: AppState, players: List<PlayerUiState>, chosen: ControlId?) {
    Shell(state, Tab.Music) { padding ->
        CompositionLocalProvider(LocalCovers provides renderCovers()) {
            MusicScreen(
                state = musicUiState(players, chosen = chosen),
                onSend = { _, _, _ -> },
                contentPadding = padding,
            )
        }
    }
}

// What the TV plays in "tv": an app that tells nothing but its name.
private const val APP = "Prime Video"

// How far "scrolled" scrolls the remote, in dp: its keys some way under its head.
private const val UNDER_HEAD = 120f

// The sheet of the first music Music shows: its speakers, then the other music and the speakers that play nothing.
@Composable
private fun Speakers(players: List<PlayerUiState>) {
    val music = musicUiState(players)
    val group = checkNotNull(music.streams.firstOrNull())
    val listed = (group.members + group.candidates).map { it.id }.toSet()
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(
                title = stringResource(R.string.music_group),
                subtitle = whatPlays(group.leader),
                onClose = {},
                actions = listOfNotNull(allSpeakers(group = group, onSend = { _, _, _ -> })),
            ) {
                SpeakersContent(
                    group = group,
                    onSend = { _, _, _ -> },
                    others = music.streams.drop(1),
                    idle = music.idle.filter { it.id !in listed },
                )
            }
        }
    }
}

@Composable
private fun Remote(state: AppState, index: Int) {
    val players = players(state)
    val tvs = players.filter { it.isTv }
    Shell(state, Tab.Remote) { padding ->
        RemoteScreen(
            state = remoteUiState(players, tvs.getOrNull(index)?.id),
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
            modifier = Modifier.fillMaxWidth().background(Zuhause.colours.bg).padding(Spacing.page),
            verticalArrangement = Arrangement.spacedBy(Spacing.item),
        ) {
            players.forEach { PlayerCard(player = it, onSend = { _, _, _ -> }, onOpen = {}) }
            PlayerBar(players = players, startOrder = players.order(), onSend = { _, _, _ -> }, onOpen = {})
        }
    }
}

// The bar while the TV shows an app and the speakers play their music, the TV in front, as it started last, with the
// strip that tells which of them shows; under it the bar of the speakers' music alone, paused.
@Composable
private fun Bars(players: List<PlayerUiState>) {
    val tv = players.first { it.isTv && it.media != null }
    val watching = players.map { if (it.id == tv.id) it.showingApp() else it }
    val paused = players.map { if (it.isPlaying) it.copy(media = it.media?.copy(phase = MediaPhase.Paused)) else it }
    ZuhauseTheme {
        CompositionLocalProvider(LocalCovers provides renderCovers()) {
            Column(
                modifier = Modifier.fillMaxWidth().background(Zuhause.colours.bg).padding(vertical = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.section),
            ) {
                val order = listOf(tv.id) + watching.order().filter { it != tv.id }
                PlayerBar(players = watching, startOrder = order, onSend = { _, _, _ -> }, onOpen = {})
                PlayerBar(players = paused, startOrder = paused.order(), onSend = { _, _, _ -> }, onOpen = {})
            }
        }
    }
}

// The TV as it shows an app that tells nothing but its name: no title, no cover and no one it is by.
private fun PlayerUiState.showingApp(): PlayerUiState =
    copy(
        media =
        media?.copy(
            phase = MediaPhase.Playing,
            title = null,
            artist = null,
            picture = null,
            app = APP,
            duration = null,
            position = null,
            group = emptyList(),
        ),
    )

// The sheet of the first speaker that plays nothing, with the music it could play along with.
@Composable
private fun SpeakerSheet(players: List<PlayerUiState>) {
    val speaker = checkNotNull(musicUiState(players).idle.firstOrNull())
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(
                title = speaker.name,
                subtitle = playerSubtitle(speaker),
                onClose = {},
                actions = playerActions(player = speaker, onSend = { _, _, _ -> }),
            ) {
                PlayerDetails(player = speaker, onSend = { _, _, _ -> }, streams = playAlongOf(players, speaker.id))
            }
        }
    }
}

@Composable
private fun Sheet(players: List<PlayerUiState>) {
    val tv = players.first { it.isTv }
    ZuhauseTheme {
        SheetOnCanvas {
            SheetFrame(
                title = tv.name,
                subtitle = playerSubtitle(tv),
                onClose = {},
                actions = playerActions(player = tv, onSend = { _, _, _ -> }),
            ) {
                PlayerDetails(player = tv, onSend = { _, _, _ -> })
            }
        }
    }
}

// The player as it is once what it played has ended: idle, with nothing loaded and playing with no one.
private fun PlayerUiState.silent(): PlayerUiState =
    copy(media = media?.copy(phase = MediaPhase.Idle, title = null, artist = null, picture = null, group = emptyList()))
