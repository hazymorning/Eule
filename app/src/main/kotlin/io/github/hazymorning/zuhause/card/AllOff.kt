package io.github.hazymorning.zuhause.card

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.control.Haptics
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.state.UndoNote
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.layout.LayoutKey
import kotlinx.coroutines.delay

/**
 * "All off" that can be undone: it turns off the lights that are on, or with a room's power button all that is on in
 * the room, and, for `Timing.undoDwell`, its note offers to turn each of them on again as it was.
 */
@Stable
class AllOff internal constructor(internal val haptics: Haptics) {
    internal var undoable by mutableStateOf<Undoable?>(null)

    /**
     * Turns off [lights], each with its brightness where it has one, as a use of [subjects], and offers to undo it.
     */
    fun turnOff(lights: Map<ControlId, Int?>, subjects: List<LayoutKey>, onSend: SendCommand) {
        if (lights.isEmpty()) return
        haptics.toggle(isOn = false)
        onSend(Command.TurnOff(lights.keys.toList()), subjects, true)
        undoable = Undoable(lights, subjects)
    }

    /**
     * Turns off the room [name] as [off] says, as one use of [subjects], and offers to undo it: the lights on again
     * at their brightness, the players on again, or playing again.
     */
    fun turnOffRoom(name: String, off: RoomOff, subjects: List<LayoutKey>, onSend: SendCommand) {
        haptics.toggle(isOn = false)
        val lights = off.lights.keys.toList().takeIf { it.isNotEmpty() }?.let(Command::TurnOff)
        (listOfNotNull(lights) + off.players.map { it.off }).forEachIndexed { index, command ->
            onSend(command, subjects, index == 0)
        }
        undoable =
            Undoable(lights = off.lights, subjects = subjects, players = off.players.map { it.back }, room = name)
    }

    /**
     * What "All off" turned off, and what it was a use of; with a room's power button also what brings its [players]
     * back, and the [room]'s name.
     */
    internal data class Undoable(
        val lights: Map<ControlId, Int?>,
        val subjects: List<LayoutKey>,
        val players: List<Command> = emptyList(),
        val room: String? = null,
    )
}

/**
 * What the heading over a room's [lights] does, on Lights and in the room alike: All off while one of them is on,
 * which can be undone, else All on.
 */
fun AllOff.switchAll(lights: List<CardUiState>, subjects: List<LayoutKey>, onSend: SendCommand) {
    val lit = litLights(lights)
    if (lit.isNotEmpty()) {
        turnOff(lit, subjects, onSend)
    } else {
        onSend(Command.TurnOn(lights.flatMap { it.controls }), subjects, true)
    }
}

@Composable
fun rememberAllOff(): AllOff {
    val haptics = rememberHaptics()
    return remember(haptics) { AllOff(haptics) }
}

/** The lights of [cards] that are on, each with its brightness where it can be set: what "All off" turns off. */
fun litLights(cards: List<CardUiState>): Map<ControlId, Int?> =
    buildMap {
        for (card in cards) {
            val light = card.state as? ControlState.Light
            if (light?.isOn != true) continue
            val brightness = light.brightness?.takeIf { card.capabilities.canSetBrightness }
            card.controls.forEach { put(it, brightness) }
        }
    }

/**
 * The note after "All off", while it can be undone: Undo turns each light on again at its brightness, and each player
 * back on. It stays longer where the phone asks notes with controls to, as with TalkBack.
 */
@Composable
fun AllOffNote(allOff: AllOff, onSend: SendCommand, modifier: Modifier = Modifier) {
    val undoable = allOff.undoable
    val accessibility = LocalAccessibilityManager.current
    LaunchedEffect(undoable) {
        if (undoable != null) {
            val dwell = Timing.undoDwell.inWholeMilliseconds
            val asked =
                accessibility?.calculateRecommendedTimeoutMillis(
                    originalTimeoutMillis = dwell,
                    containsText = true,
                    containsControls = true,
                )
            delay(asked ?: dwell)
            allOff.undoable = null
        }
    }
    AnimatedContent(
        targetState = undoable,
        modifier = modifier,
        transitionSpec = {
            slideInVertically(Motion.slide) { it } + fadeIn(Motion.fade()) togetherWith fadeOut(Motion.fade()) using
                SizeTransform { _, _ -> Motion.fold }
        },
        label = "undo",
    ) { shown ->
        if (shown != null) {
            UndoNote(
                text =
                shown.room?.let { stringResource(R.string.room_turned_off, it) }
                    ?: pluralStringResource(R.plurals.lights_turned_off, shown.lights.size, shown.lights.size),
                onUndo = {
                    allOff.undoable = null
                    allOff.haptics.toggle(isOn = true)
                    restore(shown, onSend)
                },
            )
        }
    }
}

// Each light on again at the brightness it had, the lights of one brightness in one command, and each player back;
// no use of its own.
private fun restore(undoable: AllOff.Undoable, onSend: SendCommand) {
    val byBrightness = undoable.lights.entries.groupBy(keySelector = { it.value }, valueTransform = { it.key })
    byBrightness.forEach { (brightness, lights) ->
        val command = if (brightness == null) Command.TurnOn(lights) else Command.SetBrightness(lights, brightness)
        onSend(command, undoable.subjects, false)
    }
    undoable.players.forEach { onSend(it, undoable.subjects, false) }
}
