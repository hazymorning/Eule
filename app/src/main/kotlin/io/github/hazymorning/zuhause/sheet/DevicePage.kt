package io.github.hazymorning.zuhause.sheet

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.card.cardGlyph
import io.github.hazymorning.zuhause.card.lookOf
import io.github.hazymorning.zuhause.card.rememberClimateSteps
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
 * What a device's sheet shows, as a sheet takes it: the device's glyph, in the accent while it is on ([isActive]), its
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
 * The sheet of [state]'s device. Its head tells how the device is, once: its room, then its state, as its tile tells
 * it but for what a control on the sheet shows itself ([sheetStatus]), such as a lamp's brightness, which its slider
 * shows, or whether what only switches is on, which its switch says ([onlySwitches]); a camera, whose tile names only
 * what it is, keeps to its room, and a scene tells when it last ran. A light's own switch stands at the head's end
 * where the light has more to set ([powerSwitch]). A thermostat's target, which its keys step, and a lock's code,
 * which its hold sends, live here, so that they outlast what the sheet shows of them. Every control sends through
 * [send] with whether the command is a use of its own; [still] fetches a camera's still.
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
    val isTold = card.type !in unstated && !onlySwitches(card)
    val told = sheetStatus(card).takeIf { isTold || card.state == ControlState.Unavailable }
    return DevicePage(
        title = card.name,
        subtitle = listOfNotNull(card.roomName, told).joinToString(Formats.SEPARATOR).ifEmpty { null },
        glyph = cardGlyph(card),
        isActive = lookOf(card) == CardLook.Active,
        headEnd = powerSwitch(state = state, send = send),
        foot = deviceFoot(state = state, send = send, code = code),
        details = deviceDetails(state = state, send = send),
        content = { DetailsSheet(state = state, send = send, still = still, steps = steps, code = code) },
    )
}

private val unstated = setOf(CardType.Camera)
