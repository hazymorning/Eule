package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import io.github.hazymorning.zuhause.card.cardGlyph
import io.github.hazymorning.zuhause.card.lookOf
import io.github.hazymorning.zuhause.card.nameInRoom
import io.github.hazymorning.zuhause.card.rememberClimateSteps
import io.github.hazymorning.zuhause.card.roomBesides
import io.github.hazymorning.zuhause.card.sheetStatus
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.sheet.SheetFoot
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.ControlState

/**
 * What a device's sheet shows, as a sheet takes it: the device's glyph, filled while it is on ([isActive]), its
 * name, the one line under it and a light's switch at the head's end where it has one ([headEnd]), its controls under
 * the head ([DetailsSheet]), what it holds further, folded away until it is wanted ([details]), and what the sheet is
 * there to do at its foot, if anything ([deviceFoot]).
 */
internal class DevicePage(
    val title: String,
    val subtitle: String?,
    val glyph: Glyph,
    val isActive: Boolean,
    val headEnd: (@Composable () -> Unit)?,
    val foot: SheetFoot?,
    val details: (@Composable ColumnScope.() -> Unit)?,
    val content: @Composable ColumnScope.() -> Unit,
)

/**
 * The sheet of [state]'s device. Its head tells how the device is, once: its name, without its room's at its start
 * ([nameInRoom]), as the room stands under it, then its state, as its tile tells it but for what a control on the sheet
 * shows itself ([sheetStatus]), such as a lamp's brightness, which its slider shows; a camera, whose tile names only
 * what it is, keeps to its room, and a scene tells when it last ran. A light's own switch, and that of what only
 * switches, stands at the head's end ([powerSwitch]), and then, with the glyph filled while it is on, tells whether it
 * is on, so that the line under the name does not, but where it cannot be reached. A thermostat's target, which
 * its keys step, and a lock's code, which its hold sends, live here, so that they outlast what the sheet shows of them.
 * Every control sends through [send] with whether the command is a use of its own; [still] fetches a camera's still.
 */
@Composable
internal fun devicePage(
    state: DetailsSheetUiState,
    send: (Command, Boolean) -> Unit,
    still: suspend (ControlId) -> ByteArray?,
): DevicePage {
    val card = state.card
    val steps = key(card.key) { rememberClimateSteps(card, send) }
    val code = remember(card.key) { TextFieldState() }
    val switch = powerSwitch(state = state, send = send)
    // The glyph and a switch at the head's end tell whether the device is on, so that the line under it does not again.
    val isTold = card.type !in unstated && switch == null
    val told = sheetStatus(card).takeIf { isTold || card.state == ControlState.Unavailable }
    return DevicePage(
        title = nameInRoom(card.name, card.roomName, LocalConfiguration.current.locales[0]),
        subtitle =
        listOfNotNull(roomBesides(card.name, card.roomName), told).joinToString(Formats.SEPARATOR).ifEmpty { null },
        glyph = cardGlyph(card),
        isActive = lookOf(card) == CardLook.Active,
        headEnd = switch,
        foot = deviceFoot(state = state, send = send, code = code),
        details = deviceDetails(state = state, send = send),
        content = { DetailsSheet(state = state, send = send, still = still, steps = steps, code = code) },
    )
}

private val unstated = setOf(CardType.Camera)
