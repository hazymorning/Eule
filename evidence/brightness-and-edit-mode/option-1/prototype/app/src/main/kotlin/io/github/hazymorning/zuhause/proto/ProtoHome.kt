package io.github.hazymorning.zuhause.proto

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

class EventLog(private val now: () -> Long) {
    val lines = mutableListOf<String>()
    fun add(text: String) { lines += "t=${now()} $text" }
    fun count(prefix: String) = lines.count { it.substringAfter(' ').startsWith(prefix) }
}

class RecordingHaptics(private val log: EventLog) : HapticFeedback {
    override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
        log.add("haptic $hapticFeedbackType")
    }
}

class ProtoState(val log: EventLog) {
    var editing by mutableStateOf(false)
    var selected by mutableStateOf<String?>(null)
    var picked by mutableStateOf<String?>(null)
    var pickedOffset by mutableStateOf(Offset.Zero)
    var lightOn by mutableStateOf(false)
    var lightLevel by mutableFloatStateOf(0.6f)
    var dragLevel by mutableStateOf<Float?>(null)
    var lockCompleted by mutableIntStateOf(0)
    var hint by mutableStateOf<String?>(null)
    var openedRoom by mutableStateOf<Int?>(null)
    var cardRecompositions = 0
    var labelRecompositions = 0
    var draws = 0
    val scroll = ScrollState(0)
    val pager = PagerState(currentPage = 0) { 3 }

    fun shownLevel(): Float = dragLevel ?: if (lightOn) lightLevel else 0f

    fun edit(target: String?) {
        if (!editing) {
            editing = true
            log.add("edit mode on, target=$target")
        }
    }
}

/** Conflated: at most one command in flight per light, the newest value replaces a queued one. */
class BrightnessSender(scope: CoroutineScope, roundTripMillis: Long, minSpacingMillis: Long, private val log: EventLog) {
    private val channel = Channel<Int>(Channel.CONFLATED)
    private var lastSent: Int? = null

    init {
        scope.launch {
            for (percent in channel) {
                if (percent == lastSent) continue
                lastSent = percent
                log.add(if (percent == 0) "command start turn_off" else "command start brightness_pct=$percent")
                delay(roundTripMillis)
                log.add("command result brightness_pct=$percent")
                delay((minSpacingMillis - roundTripMillis).coerceAtLeast(0))
            }
        }
    }

    /** During a drag, 0 % is not sent: the light turns off only when the drag ends at 0. */
    fun offer(level: Float, final: Boolean = false) {
        val percent = (level * 100).roundToInt()
        if (percent == 0 && !final) return
        channel.trySend(percent)
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ProtoHome(state: ProtoState, roundTripMillis: Long = 120, minSpacingMillis: Long = 150) {
    val scope = rememberCoroutineScope()
    val sender = remember { BrightnessSender(scope, roundTripMillis, minSpacingMillis, state.log) }
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .fillMaxSize()
            .testTag("root")
            .longPressAnywhere(
                onLongPress = {
                    if (!state.editing) haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    state.edit("page")
                },
                onTap = { if (state.editing) state.selected = null },
            ),
    ) {
        Column(
            Modifier
                .fillMaxSize()
                .testTag("page")
                .verticalScroll(state.scroll),
        ) {
            Box(Modifier.fillMaxWidth().height(120.dp).testTag("header")) {
                BasicText(
                    "4 lights on",
                    Modifier
                        .align(Alignment.BottomStart)
                        .padding(16.dp)
                        .testTag("status")
                        .combinedClickable(
                            onClick = { state.log.add("status part opened") },
                            onLongClick = { state.edit("status") },
                            onLongClickLabel = "Edit",
                        ),
                )
            }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                LightCard(state, sender)
                LockCard(state)
            }
            Spacer(Modifier.height(16.dp))
            RoomRow(state)
            Spacer(Modifier.height(16.dp))
            Row(Modifier.padding(horizontal = 16.dp)) { SwitchCard(state) }
            Spacer(Modifier.height(1600.dp).testTag("filler"))
        }
    }
}

@Composable
fun LightCard(state: ProtoState, sender: BrightnessSender) {
    SideEffect { state.cardRecompositions++ }
    val haptics = LocalHapticFeedback.current
    val offset = if (state.picked == "light") state.pickedOffset else Offset.Zero
    Box(
        Modifier
            .offset { IntOffset(offset.x.roundToInt(), offset.y.roundToInt()) }
            .size(160.dp, 96.dp)
            .testTag("light")
            .semantics {
                stateDescription = if (state.shownLevel() > 0f) "On, ${(state.shownLevel() * 100).roundToInt()}%" else "Off"
                progressBarRangeInfo = ProgressBarRangeInfo(state.shownLevel() * 100f, 0f..100f, steps = 9)
                setProgress { value ->
                    state.lightLevel = value / 100f
                    state.lightOn = value > 0f
                    sender.offer(value / 100f)
                    true
                }
                onLongClick(label = "Edit") { state.edit("light"); true }
                customActions = listOf(CustomAccessibilityAction("Open details") { true })
            }
            .brightnessDrag(
                enabled = !state.editing,
                level = state::shownLevel,
                onStart = { level ->
                    state.log.add("brightness drag start at ${(level * 100).roundToInt()}%")
                    state.dragLevel = level
                },
                onChange = { level ->
                    state.dragLevel = level
                    sender.offer(level)
                },
                onStop = { level ->
                    state.log.add("brightness drag stop at ${(level * 100).roundToInt()}%")
                    sender.offer(level, final = true)
                    state.lightOn = level > 0f
                    if (level > 0f) state.lightLevel = level
                    state.dragLevel = null
                },
            )
            .clickable {
                if (state.editing) {
                    state.selected = "light"
                    state.log.add("selected light")
                } else {
                    state.lightOn = !state.lightOn
                    haptics.performHapticFeedback(if (state.lightOn) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    state.log.add("toggle light -> ${if (state.lightOn) "on" else "off"}")
                }
            }
            .pickUp(
                enabled = true,
                onPickUp = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    state.edit("light")
                    state.picked = "light"
                    state.pickedOffset = Offset.Zero
                    state.log.add("picked up light")
                },
                onMove = { state.pickedOffset += it },
                onDrop = {
                    if (state.picked == "light") {
                        state.log.add("dropped light moved=(${state.pickedOffset.x.roundToInt()},${state.pickedOffset.y.roundToInt()})")
                        state.selected = "light"
                    }
                    state.picked = null
                },
            )
            .drawBehind {
                state.draws++
                drawRect(Color(0xFF333333))
                drawRect(Color(0xFFFFD27A), size = Size(size.width * state.shownLevel(), size.height))
            },
    ) {
        LightLabel(state)
        if (state.editing) {
            Box(
                Modifier
                    .align(Alignment.TopEnd)
                    .size(48.dp)
                    .testTag("light-grip")
                    .grip(
                        onPickUp = { state.picked = "light"; state.pickedOffset = Offset.Zero; state.log.add("grip picked light") },
                        onMove = { state.pickedOffset += it },
                        onDrop = { state.log.add("grip dropped light moved=(${state.pickedOffset.x.roundToInt()},${state.pickedOffset.y.roundToInt()})"); state.picked = null },
                    ),
            )
        }
    }
}

@Composable
private fun LightLabel(state: ProtoState) {
    SideEffect { state.labelRecompositions++ }
    val level = state.dragLevel
    BasicText(if (level != null) "${(level * 100).roundToInt()}%" else "Kitchen", Modifier.padding(12.dp))
}

@Composable
fun LockCard(state: ProtoState) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(160.dp, 96.dp)
            .testTag("lock")
            .semantics {
                onLongClick(label = "Edit") { state.edit("lock"); true }
                customActions = listOf(CustomAccessibilityAction("Unlock") { state.lockCompleted++; true })
            }
            .clickable {
                if (state.editing) {
                    state.selected = "lock"
                    state.log.add("selected lock")
                } else {
                    state.hint = "Hold to unlock"
                    haptics.performHapticFeedback(HapticFeedbackType.Reject)
                    state.log.add("lock tap: hint shown")
                }
            }
            .hold(
                enabled = !state.editing,
                durationMillis = 1500,
                onStart = {
                    state.log.add("lock hold start")
                    scope.launch { progress.animateTo(1f, tween(1500, easing = LinearEasing)) }
                },
                onCancel = {
                    state.log.add("lock hold cancelled at ${(progress.value * 100).roundToInt()}%")
                    scope.launch { progress.animateTo(0f, tween(200)) }
                },
                onComplete = {
                    haptics.performHapticFeedback(HapticFeedbackType.Confirm)
                    state.lockCompleted++
                    state.log.add("lock hold complete -> unlock command")
                },
            )
            .pickUp(
                enabled = state.editing,
                onPickUp = { state.picked = "lock"; state.log.add("picked up lock") },
                onMove = { state.pickedOffset += it },
                onDrop = { state.picked = null },
            )
            .drawBehind {
                drawRect(Color(0xFF333333))
                drawRect(Color(0xFF7AB8FF), size = Size(size.width * progress.value, size.height))
            },
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun RoomRow(state: ProtoState) {
    val pager = state.pager
    HorizontalPager(
        state = pager,
        pageSize = PageSize.Fixed(300.dp),
        contentPadding = PaddingValues(horizontal = 16.dp),
        pageSpacing = 12.dp,
        modifier = Modifier.testTag("rooms"),
    ) { page ->
        Box(
            Modifier
                .size(300.dp, 200.dp)
                .background(Color(0xFF556677))
                .testTag("room-$page")
                .combinedClickable(
                    onClick = { state.openedRoom = page; state.log.add("room $page opened") },
                    onLongClick = { state.edit("room-$page") },
                    onLongClickLabel = "Edit",
                ),
        ) {
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp)
                    .size(64.dp)
                    .background(Color.White)
                    .testTag("room-light-$page")
                    .combinedClickable(
                        onClick = { state.log.add("room light $page toggled") },
                        onLongClick = { state.edit("room-light-$page") },
                        onLongClickLabel = "Edit",
                    ),
            )
        }
    }
}

@Composable
fun SwitchCard(state: ProtoState) {
    var on by remember { mutableStateOf(false) }
    val haptics = LocalHapticFeedback.current
    Box(
        Modifier
            .size(160.dp, 96.dp)
            .testTag("switch")
            .background(if (on) Color.Yellow else Color.DarkGray)
            .clickable {
                if (state.editing) {
                    state.selected = "switch"
                } else {
                    on = !on
                    haptics.performHapticFeedback(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)
                    state.log.add("toggle switch -> $on")
                }
            }
            .pickUp(
                enabled = true,
                onPickUp = { state.edit("switch"); state.picked = "switch"; state.log.add("picked up switch") },
                onMove = { state.pickedOffset += it },
                onDrop = { state.picked = null; state.log.add("dropped switch") },
            ),
    )
}
