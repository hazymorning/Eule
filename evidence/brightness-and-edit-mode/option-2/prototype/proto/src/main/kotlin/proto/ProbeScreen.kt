package proto

import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.lazy.LazyListState
import kotlin.math.roundToInt

enum class Variant { Proposed, SeedVertical, ClickableFirst }

class Probe(val variant: Variant, val showSwitches: Boolean = false) {
    val lines = mutableListOf<String>()
    val counts = mutableMapOf<String, Int>()
    var clock: () -> Long = { 0L }
    var isEditing by mutableStateOf(false)
    private val brightness = mutableStateMapOf<String, Float>()
    lateinit var page: ScrollState
    lateinit var roomRow: LazyListState

    fun brightness(name: String): Float = brightness[name] ?: 0.5f

    val dragPx = mutableMapOf<String, Float>()

    fun slide(name: String, fraction: Float) {
        brightness[name] = (brightness(name) + fraction).coerceIn(0f, 1f)
    }

    fun set(name: String, value: Float) {
        brightness[name] = value.coerceIn(0f, 1f)
        record("brightnessSet:$name ${percent(name)}")
    }

    fun percent(name: String): Int = (brightness(name) * 100).roundToInt()

    fun record(event: String) {
        val key = event.substringBefore(' ')
        counts[key] = (counts[key] ?: 0) + 1
        lines += "%6d ms  %s".format(clock(), event)
    }

    fun count(key: String): Int = counts[key] ?: 0
}

private val haptics = { probe: Probe ->
    object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            probe.record("haptic:$hapticFeedbackType")
        }
    }
}

@Composable
fun ProbeScreen(probe: Probe) {
    probe.page = rememberScrollState()
    probe.roomRow = rememberLazyListState()
    CompositionLocalProvider(LocalHapticFeedback provides remember { haptics(probe) }) {
        val backgroundEditHaptic = rememberEditHaptic()
        Box(
            Modifier
                .fillMaxSize()
                .editOnLongPress(!probe.isEditing) {
                    probe.record("edit:background")
                    backgroundEditHaptic()
                    probe.isEditing = true
                },
        ) {
            Column(Modifier.verticalScroll(probe.page).padding(horizontal = 16.dp)) {
                BasicText("Good evening", Modifier.fillMaxWidth().height(64.dp).testTag("header"))
                val timeout = androidx.compose.ui.platform.LocalViewConfiguration.current.longPressTimeoutMillis
                LaunchedEffect(timeout) { probe.record("  long press timeout $timeout ms") }
                if (probe.showSwitches) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SwitchCard("plain", probe, guard = false)
                        SwitchCard("guarded", probe, guard = true)
                    }
                    Box(Modifier.height(8.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LightCard("desk", probe)
                    LightCard("ceiling", probe)
                }
                Box(Modifier.height(8.dp))
                LockCard("door", probe)
                Box(Modifier.height(8.dp))
                LazyRow(
                    state = probe.roomRow,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.testTag("roomRow"),
                ) {
                    items(5) { RoomCard(it, probe) }
                }
                repeat(12) { row ->
                    Box(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        LightCard("r${row}a", probe)
                        LightCard("r${row}b", probe)
                    }
                }
            }
        }
    }
}

@Composable
private fun LightCard(name: String, probe: Probe) {
    var width by remember { mutableIntStateOf(1) }
    val state = rememberDraggableState { delta ->
        if (!probe.isEditing) {
            probe.dragPx[name] = (probe.dragPx[name] ?: 0f) + delta
            probe.slide(name, delta / width)
        }
    }
    val percent = probe.percent(name)
    Box(
        Modifier
            .size(160.dp, 120.dp)
            .testTag("light-$name")
            .onSizeChanged { width = it.width }
            .cardInput(
                isEditing = probe.isEditing,
                onTap = { probe.record("toggle:$name") },
                onEdit = {
                    probe.record("edit:card:$name")
                    probe.isEditing = true
                },
                onSelect = { probe.record("select:$name") },
                onTapLabel = "Turn off",
                brightness = state,
                brightnessOrientation =
                    if (probe.variant == Variant.SeedVertical) Orientation.Vertical else Orientation.Horizontal,
                onBrightnessStart = { probe.record("slideStart:$name ${probe.percent(name)}") },
                onBrightnessStop = { probe.record("slideStop:$name ${probe.percent(name)} (deltas %.0f px of %d px card)".format(probe.dragPx[name] ?: 0f, width)) },
                clickableFirst = probe.variant == Variant.ClickableFirst,
            )
            .semantics {
                contentDescription = name
                stateDescription = "On, $percent %"
                progressBarRangeInfo = ProgressBarRangeInfo(probe.brightness(name), 0f..1f, steps = 9)
                setProgress("Brightness") { value ->
                    probe.set(name, value)
                    true
                }
            },
    )
}

@Composable
private fun SwitchCard(name: String, probe: Probe, guard: Boolean) {
    val swallow = rememberDraggableState { }
    Box(
        Modifier
            .size(160.dp, 120.dp)
            .testTag("switch-$name")
            .cardInput(
                isEditing = probe.isEditing,
                onTap = { probe.record("toggle:$name") },
                onEdit = {
                    probe.record("edit:card:$name")
                    probe.isEditing = true
                },
                onSelect = { probe.record("select:$name") },
                onTapLabel = "Turn on",
                brightness = if (guard) swallow else null,
            ),
    )
}

@Composable
private fun LockCard(name: String, probe: Probe) {
    val interactions = remember { MutableInteractionSource() }
    LaunchedEffect(interactions) {
        interactions.interactions.collect { probe.record("lockPress:${it::class.simpleName}") }
    }
    HoldScope(holdMillis = LOCK_HOLD_MILLIS) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(96.dp)
                .testTag("lock-$name")
                .cardInput(
                    isEditing = probe.isEditing,
                    onTap = { probe.record("lockHint:$name") },
                    onEdit = { probe.record("edit:lock:$name") },
                    onSelect = { probe.record("select:$name") },
                    onTapLabel = null,
                    interactionSource = interactions,
                    hapticFeedbackEnabled = false,
                    onLongPress = { probe.record("lockOperate:$name") },
                    onLongPressLabel = "Unlock",
                )
                .semantics {
                    contentDescription = name
                    customActions =
                        listOf(
                            CustomAccessibilityAction("Edit") {
                                probe.record("edit:lock-action:$name")
                                probe.isEditing = true
                                true
                            },
                        )
                },
        )
    }
}

@Composable
private fun RoomCard(index: Int, probe: Probe) {
    Box(
        Modifier
            .size(280.dp, 180.dp)
            .testTag("room-$index")
            .cardInput(
                isEditing = probe.isEditing,
                onTap = { probe.record("open:room$index") },
                onEdit = {
                    probe.record("edit:room:$index")
                    probe.isEditing = true
                },
                onSelect = { probe.record("select:room$index") },
                onTapLabel = "Open",
            ),
    ) {
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .size(64.dp)
                .testTag("roomLight-$index")
                .cardInput(
                    isEditing = probe.isEditing,
                    onTap = { probe.record("roomLight:room$index") },
                    onEdit = {
                        probe.record("edit:roomLight:$index")
                        probe.isEditing = true
                    },
                    onSelect = { probe.record("select:roomLight$index") },
                    onTapLabel = "Turn on",
                ),
        )
    }
}

const val LOCK_HOLD_MILLIS = 1000L

