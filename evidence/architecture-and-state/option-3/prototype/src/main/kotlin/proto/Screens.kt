package proto

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.State
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue

object Counters {
    var presenter = 0
    var screen = 0
    var status = 0
    var cards = 0
    var coarseScreen = 0
    var coarseStatus = 0
    var coarseCards = 0
    val shownLog = ArrayList<ControlState>()
    var sink: Any? = null
    var watched: ControlId? = null

    fun reset() {
        presenter = 0; screen = 0; status = 0; cards = 0
        coarseScreen = 0; coarseStatus = 0; coarseCards = 0
        shownLog.clear()
    }
}

// Fine-grained: the presenter builds structure and hands out live handles; leaves read them.

@Immutable
data class CardUiState(val id: ControlId, val name: String, val live: LiveControl)

@Immutable
data class RoomUiState(val cards: List<CardUiState>, val lightsOn: State<Int>)

@Composable
fun roomUiState(liveHome: LiveHome): RoomUiState {
    Counters.presenter++
    val home = liveHome.home
    val cards = remember(home) {
        home.controls.filterNot { it.isAuxiliary }.mapNotNull { control ->
            liveHome.control(control.id)?.let { CardUiState(control.id, control.name, it) }
        }
    }
    val lightsOn = remember(cards) {
        val lights = cards.filter { it.id.value.startsWith("light.") }.map { it.live }
        computedStateOf { lights.count { it.shown is ControlState.On } }
    }
    return RoomUiState(cards, lightsOn)
}

@Composable
fun RoomScreen(uiState: RoomUiState) {
    Counters.screen++
    StatusLine(uiState.lightsOn)
    for (card in uiState.cards) {
        key(card.id) { Card(card.live) }
    }
}

@Composable
fun StatusLine(lightsOn: State<Int>) {
    Counters.sink = lightsOn.value
    Counters.status++
}

@Composable
fun Card(live: LiveControl) {
    val shown = live.shown
    Counters.cards++
    if (live.id == Counters.watched) Counters.shownLog += shown
}

@Composable
fun FineRoot(liveHome: LiveHome) {
    RoomScreen(roomUiState(liveHome))
}

// Coarse baseline: one immutable map replaced on every message, values passed down.

class CoarseHome {
    var states: Map<ControlId, ControlState> by mutableStateOf(emptyMap())
}

@Composable
fun CoarseRoot(home: CoarseHome, ids: List<ControlId>) {
    Counters.coarseScreen++
    val states = home.states
    CoarseStatus(states.count { it.key.value.startsWith("light.") && it.value is ControlState.On })
    for (id in ids) {
        key(id) { ValueCard(id, states[id] ?: ControlState.Unknown) }
    }
}

@Composable
fun CoarseStatus(lightsOn: Int) {
    Counters.sink = lightsOn
    Counters.coarseStatus++
}

@Composable
fun ValueCard(id: ControlId, state: ControlState) {
    Counters.sink = id to state
    Counters.coarseCards++
}
