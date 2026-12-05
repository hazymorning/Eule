package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.card.status
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * What a device's sheet shows, as a sheet takes it: the device's name, the one line under it, its switch for the
 * head's end where it has one, and its controls under the head.
 */
internal class DevicePage(
    val title: String,
    val subtitle: String?,
    val action: (@Composable () -> Unit)?,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * The sheet of [state]'s device. Its head tells how the device is, once, as its tile does: its room, then its state
 * in the tile's words, or the value a finger is setting on the sheet while it holds a control ([HeldStatus]); a scene
 * and a camera, whose tile names only what they are, keep to their room. What switches has its switch in the head.
 * Every control sends through [send] with whether the command is a use of its own; [still] fetches a camera's still.
 */
@Composable
internal fun devicePage(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
): DevicePage {
    val card = state.card
    val held = remember(card.key) { HeldStatus() }
    val told = held.text ?: status(card).takeIf { card.type !in unstated || card.state == ControlState.Unavailable }
    return DevicePage(
        title = card.name,
        subtitle = listOfNotNull(card.roomName, told).joinToString(Formats.SEPARATOR).ifEmpty { null },
        action = power(state, send),
        content = { DetailsSheet(state = state, send = send, still = still, held = held) },
    )
}

private val unstated = setOf(CardType.Scene, CardType.Camera)

/**
 * What a sheet's controls tell its head in place of the device's own state: the value a finger is setting, or has
 * just set, such as a brightness on its way to the lamp; none while the head tells the state.
 */
@Stable
internal class HeldStatus {
    var text: String? by mutableStateOf(null)
        private set

    /** Tells the head [value], or the device's own state again where it is null, for as long as the control shows. */
    @Composable
    fun Tell(value: String?) {
        SideEffect { text = value }
        DisposableEffect(this) { onDispose { text = null } }
    }
}

// The switch of a light, or of what only switches, at the end of its sheet's head, as its tile has it: the power glyph,
// in the accent while it is on. Nothing for a device that is out of reach.
@Composable
private fun power(state: DetailsSheetUiState, send: (Command, Boolean) -> Unit): (@Composable () -> Unit)? {
    val card = state.card
    val isOn =
        when (val now = card.state) {
            is ControlState.Light -> now.isOn
            is ControlState.Switch -> now.isOn
            else -> return null
        }
    val haptics = rememberHaptics()
    val description = stringResource(if (isOn) R.string.card_turn_off else R.string.card_turn_on, card.name)
    return {
        RoundButton(
            glyph = Glyph.Power,
            description = description,
            onTap = {
                haptics.toggle(!isOn)
                send(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true)
            },
            tone = if (isOn) RoundTone.On else RoundTone.Off,
            size = Sizes.button,
            isPending = card.isPending,
            isEnabled = !state.isDisabled,
        )
    }
}
