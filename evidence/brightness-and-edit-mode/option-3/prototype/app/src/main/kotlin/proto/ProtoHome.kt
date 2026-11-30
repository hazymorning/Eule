package proto

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

/** Everything the test reads back: what each gesture turned into. */
class Recorder {
    val log = mutableListOf<String>()
    fun add(line: String) {
        log += line
    }
    fun clear() = log.clear()
}

data class ProtoCard(val id: String, val kind: String)

class ProtoState {
    var editing by mutableStateOf(false)
    val cards = mutableStateListOf(
        ProtoCard("light-1", "light"),
        ProtoCard("switch-1", "switch"),
        ProtoCard("lock-1", "lock"),
        ProtoCard("light-2", "light"),
        ProtoCard("switch-2", "switch"),
        ProtoCard("switch-3", "switch"),
        ProtoCard("switch-4", "switch"),
        ProtoCard("switch-5", "switch"),
    )
    val on = mutableMapOf<String, Boolean>()
    val level = mutableMapOf<String, Float>()
    var lifted by mutableStateOf<String?>(null)
    var liftOffset by mutableFloatStateOf(0f)
}

val CardHeight = 120.dp
val BarHeight = 48.dp

@Composable
fun ProtoHome(state: ProtoState, rec: Recorder, listState: LazyListState = rememberLazyListState(), pagerState: PagerState = rememberPagerState { 3 }) {
    LazyColumn(state = listState, modifier = Modifier.fillMaxSize().testTag("page")) {
        item(key = "rooms") {
            HorizontalPager(state = pagerState, modifier = Modifier.fillMaxWidth().height(160.dp).testTag("roomRow")) { page ->
                RoomCard("room-$page", state, rec)
            }
        }
        items(state.cards, key = { it.id }) { card ->
            val offset = if (state.lifted == card.id) state.liftOffset else 0f
            Box(Modifier.padding(8.dp).graphicsLayer { translationY = offset }) {
                when (card.kind) {
                    "light" -> LightCard(card.id, state, rec)
                    "lock" -> LockCard(card.id, state, rec)
                    else -> SwitchCard(card.id, state, rec)
                }
            }
        }
    }
}

private fun ProtoState.onCard(id: String, event: CardEvent, rec: Recorder, onTap: () -> Unit) {
    when (event) {
        CardEvent.Tap -> if (editing) rec.add("select $id") else onTap()
        CardEvent.LongPress -> {
            if (!editing) {
                editing = true
                rec.add("edit-mode-open from $id")
            }
            lifted = id
            liftOffset = 0f
            rec.add("lift $id")
        }
        is CardEvent.Lifted -> liftOffset += event.delta.y
        CardEvent.Dropped -> {
            val from = cards.indexOfFirst { it.id == id }
            if (from >= 0) {
                val steps = (liftOffset / CardHeightPx).roundToInt()
                val to = (from + steps).coerceIn(0, cards.lastIndex)
                if (to != from) {
                    cards.add(to, cards.removeAt(from))
                    rec.add("move $id $from->$to")
                } else {
                    rec.add("drop $id in place")
                }
            }
            lifted = null
            liftOffset = 0f
        }
        CardEvent.Sideways -> if (!editing && id.startsWith("light")) rec.add("sideways-hint $id")
    }
}

/** Set by the test from the density in use; card height plus its padding, in pixels. */
var CardHeightPx = 1f

@Composable
private fun RoomCard(id: String, state: ProtoState, rec: Recorder) {
    val pointer = remember { CardPointer() }
    Box(
        Modifier.fillMaxSize().padding(8.dp).background(Color.LightGray).testTag(id)
            .cardInput(pointer) { state.onCard(id, it, rec) { rec.add("open $id") } },
    ) {
        Box(
            Modifier.align(Alignment.BottomEnd).size(64.dp).background(Color.Gray).testTag("$id-switch")
                .clickable(enabled = !state.editing) { rec.add("room-light toggle $id") },
        )
    }
}

@Composable
private fun SwitchCard(id: String, state: ProtoState, rec: Recorder) {
    val pointer = remember { CardPointer() }
    Box(
        Modifier.fillMaxWidth().height(CardHeight).background(Color.White).testTag(id)
            .cardInput(pointer) { state.onCard(id, it, rec) { rec.add("toggle $id") } },
    )
}

@Composable
private fun LightCard(id: String, state: ProtoState, rec: Recorder) {
    val pointer = remember { CardPointer() }
    var level by remember { mutableFloatStateOf(state.level[id] ?: 0.5f) }
    var on by remember { mutableStateOf(state.on[id] ?: true) }
    val throttle = remember { CommandThrottle(intervalMillis = 200) }
    Column(
        Modifier.fillMaxWidth().height(CardHeight).background(Color.White).testTag(id)
            .semantics {
                role = Role.Switch
                toggleableState = if (on) ToggleableState.On else ToggleableState.Off
                stateDescription = if (on) "On, ${(level * 100).roundToInt()} percent" else "Off"
                onClick(label = "Switch") { on = !on; rec.add("toggle $id (accessibility)"); true }
                onLongClick(label = "Edit") { state.editing = true; rec.add("edit-mode-open from $id (accessibility)"); true }
                customActions = listOf(
                    CustomAccessibilityAction("Edit") { state.editing = true; true },
                    CustomAccessibilityAction("Details") { rec.add("details $id"); true },
                )
            }
            .cardInput(pointer) {
                state.onCard(id, it, rec) { on = !on; rec.add("toggle $id -> ${if (on) "on" else "off"}") }
            },
    ) {
        Box(Modifier.weight(1f).fillMaxWidth())
        Box(
            Modifier.fillMaxWidth().height(BarHeight).background(Color(0xFFEEEEEE)).testTag("$id-bar")
                .semantics {
                    contentDescription = "Brightness"
                    progressBarRangeInfo = ProgressBarRangeInfo(if (on) level * 100f else 0f, 0f..100f, steps = 19)
                    setProgress { v ->
                        level = v / 100f
                        on = v > 0f
                        rec.add("brightness $id ${v.roundToInt()} (accessibility)")
                        true
                    }
                }
                .brightnessInput(enabled = !state.editing) { e ->
                    when (e) {
                        is BarEvent.Start -> {
                            level = e.fraction
                            on = true
                            rec.add("brightness-start $id ${(e.fraction * 100).roundToInt()}")
                            throttle.offer(e.fraction, e.uptimeMillis) { rec.add("command $id brightness_pct=${(it * 100).roundToInt()}") }
                        }
                        is BarEvent.Move -> {
                            level = e.fraction
                            throttle.offer(e.fraction, e.uptimeMillis) { rec.add("command $id brightness_pct=${(it * 100).roundToInt()}") }
                        }
                        BarEvent.End -> {
                            throttle.flush { rec.add("command $id brightness_pct=${(it * 100).roundToInt()} (final)") }
                            rec.add("brightness-end $id ${(level * 100).roundToInt()}")
                        }
                    }
                },
        )
    }
}

@Composable
private fun LockCard(id: String, state: ProtoState, rec: Recorder) {
    val pointer = remember { CardPointer() }
    Box(
        Modifier.fillMaxWidth().height(CardHeight).background(Color.White).testTag(id)
            .cardInput(pointer) { state.onCard(id, it, rec) { rec.add("hint $id hold-to-unlock") } },
    ) {
        Box(
            Modifier.align(Alignment.CenterEnd).size(72.dp).background(Color.Gray).testTag("$id-hold")
                .semantics {
                    role = Role.Button
                    contentDescription = "Front door lock"
                    onLongClick(label = "Unlock") { rec.add("unlock $id (accessibility long click)"); true }
                    customActions = listOf(CustomAccessibilityAction("Unlock") { rec.add("unlock $id (accessibility action)"); true })
                }
                .holdInput(pointer, enabled = !state.editing, durationMillis = 1200) { e ->
                    when (e) {
                        is HoldEvent.Pressed -> rec.add("hold-start $id")
                        HoldEvent.Completed -> rec.add("unlock $id")
                        HoldEvent.Released -> rec.add("hold-released-early $id")
                        HoldEvent.Cancelled -> rec.add("hold-cancelled $id")
                    }
                },
        ) { BasicText("") }
    }
}

/**
 * At most one command per interval while dragging, always the newest value; the release value is always sent.
 * (The real version also waits for the previous command's result: one command in flight per light.)
 */
class CommandThrottle(private val intervalMillis: Long) {
    private var lastSent = Long.MIN_VALUE / 2
    private var pending: Float? = null
    private var lastValue: Float? = null
    fun offer(value: Float, now: Long, send: (Float) -> Unit) {
        if (now - lastSent >= intervalMillis) {
            send(value)
            lastSent = now
            lastValue = value
            pending = null
        } else {
            pending = value
        }
    }
    fun flush(send: (Float) -> Unit) {
        val v = pending
        if (v != null && v != lastValue) send(v)
        pending = null
    }
}
