package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.card.CardAction
import io.github.hazymorning.zuhause.design.card.CardForm
import io.github.hazymorning.zuhause.design.card.CardLook
import io.github.hazymorning.zuhause.design.card.DeviceCard
import io.github.hazymorning.zuhause.design.card.DeviceIcon
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.media.MediaKeys
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import io.github.hazymorning.zuhause.media.LocalPlayerOpener
import io.github.hazymorning.zuhause.media.PlayerCard
import io.github.hazymorning.zuhause.media.playPause
import io.github.hazymorning.zuhause.media.rememberCover
import io.github.hazymorning.zuhause.media.titleOf
import io.github.hazymorning.zuhause.sheet.LocalSheets
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.onlySwitches

/**
 * A card of Home's favourites, a room or Lights, every type through the one device card: it tells the state, and a tap
 * opens what sets the device, its sheet, such as a light's switch and brightness, or a speaker's or TV's player; what
 * only switches ([onlySwitches]), such as a socket, switches at the tap instead and opens its sheet at a long press.
 * The card follows the home's state, which already holds the expectation of a command, so it changes at once. A card
 * lies across the row on one line ([isWide]), or in half of one where it is [isCompact], as among the favourites, as
 * tall as its icon with the inset around it; else it is a tile. A scene is a card like any device's, whose sheet starts
 * it; where the cards of a grid are not all tiles ([isWholeTile]), as in a room's grid, it lies as a favourite does, in
 * half the row. A speaker or TV across the row is the player card, with a player's three keys at its end; on a tile it
 * keeps play or pause there. TalkBack offers the device's one action on the card as well, such as turning a light on or
 * off, through [onSend], which takes a command and whether it is a use of its own. In edit mode ([isEditing]) the grip
 * stands at the card's end.
 */
@Composable
fun Card(
    card: CardUiState,
    onSend: (Command, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    isWide: Boolean = card.type == CardType.Media,
    isEditing: Boolean = false,
    isWholeTile: Boolean = false,
    isCompact: Boolean = false,
) {
    val opener = LocalPlayerOpener.current
    val form =
        when {
            isCompact -> CardForm.Compact
            isWide -> CardForm.Line
            else -> CardForm.Tile
        }
    when {
        card.type == CardType.Media && isWide -> {
            PlayerCard(
                player = card.player(),
                onSend = { command, _, isUse -> onSend(command, isUse) },
                onOpen = { opener.open(card.main) },
                modifier = modifier.testTag(TestTags.card(card.main.value)),
                isEditing = isEditing,
            )
        }

        card.type == CardType.Camera -> {
            CameraCard(card = card, modifier = modifier, isEditing = isEditing, form = form)
        }

        else -> {
            val sheets = LocalSheets.current
            val isPlayer = card.type == CardType.Media
            val player = card.player().takeIf { isPlayer }
            // A scene among cards of another size lies as a favourite does.
            val shape = if (card.type == CardType.Scene && !isWholeTile) CardForm.Compact else form
            DeviceCard(
                glyph = cardGlyph(card),
                name = card.name,
                status =
                when {
                    player != null -> titleOf(player)
                    // In half a row a thermostat says only what the room measures, which fits its one line.
                    isCompact -> status(card)
                    else -> climateLine(card) ?: if (isWide) wideStatus(card) else status(card)
                },
                look = lookOf(card),
                onOpen = { if (isPlayer) opener.open(card.main) else sheets.open(SheetKey.Details(card.key)) },
                modifier = modifier.testTag(TestTags.card(card.main.value)),
                action = action(card, onSend),
                isPending = card.isPending,
                error = card.error?.let { errorText(it) },
                cover = player?.let { rememberCover(it.media?.picture)?.image },
                leadsWithStatus = player?.isPlaying == true,
                isEditing = isEditing,
                form = shape,
                isSwitch = onlySwitches(card),
                end =
                player?.takeIf { shape == CardForm.Tile }?.let { shown ->
                    {
                        MediaKeys(
                            isPlaying = shown.isPlaying,
                            onPlayPause = { onSend(playPause(shown), true) },
                            isTile = true,
                        )
                    }
                },
            )
        }
    }
}

/**
 * A card as a section of icons shows it: its icon over its name, without a card, on a face of its own where the
 * section shows buttons ([hasFace]). A tap opens what the card's tap opens, the device's sheet, or a speaker's or TV's
 * player; how the device is TalkBack reads with the name, and offers the device's one action as on the card, through
 * [onSend]. In edit mode it is moved by a long press, as it has no grip.
 */
@Composable
fun CardIcon(card: CardUiState, onSend: (Command, Boolean) -> Unit, hasFace: Boolean, modifier: Modifier = Modifier) {
    val opener = LocalPlayerOpener.current
    val sheets = LocalSheets.current
    val isPlayer = card.type == CardType.Media
    DeviceIcon(
        glyph = cardGlyph(card),
        name = card.name,
        status = if (isPlayer) titleOf(card.player()) else status(card),
        look = lookOf(card),
        onOpen = { if (isPlayer) opener.open(card.main) else sheets.open(SheetKey.Details(card.key)) },
        modifier = modifier.testTag(TestTags.card(card.main.value)),
        hasFace = hasFace,
        action = action(card, onSend),
        isPending = card.isPending,
        error = card.error?.let { errorText(it) },
        isSwitch = onlySwitches(card),
    )
}

// A thermostat that is on says the target it holds, then what the room measures ("Target 21.5° · 20.6°").
@Composable
private fun climateLine(card: CardUiState): String? {
    val climate = (card.state as? ControlState.Climate)?.takeIf { it.isOn } ?: return null
    val locale = LocalConfiguration.current.locales[0]
    val target = climate.targetTemperature?.let { Formats.setTemperature(it, locale) }
    val measured = climate.temperature?.let { Formats.measuredTemperature(it, locale) }
    return listOfNotNull(target?.let { stringResource(R.string.card_target, it) }, measured)
        .joinToString(Formats.SEPARATOR)
        .ifEmpty { null }
}

/**
 * The look of [card], from its device's real or optimistic state, as Home Assistant counts a state active: on, open,
 * unlocked, playing, or out cleaning; what is off, closed, locked, idle, docked or paused is not. A real problem, such
 * as smoke, a stuck robot or a jammed lock, warns instead. The keys on the device's sheet that switch it wear the same
 * look, so that a card and its sheet never tell two states.
 */
internal fun lookOf(card: CardUiState): CardLook =
    when (val state = card.state) {
        ControlState.Unavailable -> CardLook.Offline
        is ControlState.Light -> onLook(state.isOn)
        is ControlState.Switch -> onLook(state.isOn)
        is ControlState.Climate -> onLook(state.isOn)
        is ControlState.Cover -> coverLook(state.phase)
        is ControlState.Media -> onLook(state.phase == MediaPhase.Playing)
        is ControlState.Lock -> lockLook(state.phase)
        is ControlState.Detector -> detectorLook(card.kind, state.isDetected)
        is ControlState.Vacuum -> vacuumLook(state.phase)
        ControlState.Unknown, is ControlState.Calendar, is ControlState.Value -> CardLook.Inactive
    }

private fun onLook(isOn: Boolean): CardLook = if (isOn) CardLook.Active else CardLook.Inactive

// An open blind or garage door is a state, not a problem: red marks real problems only.
private fun coverLook(phase: CoverPhase): CardLook =
    if (phase == CoverPhase.Closed) CardLook.Inactive else CardLook.Active

// A lock that is not locked is open, as an open blind is; one that is jammed is a problem.
private fun lockLook(phase: LockPhase): CardLook =
    when (phase) {
        LockPhase.Locked -> CardLook.Inactive
        LockPhase.Jammed -> CardLook.Warning
        else -> CardLook.Active
    }

// What a detector finds is a problem where it is a hazard, such as smoke or water; someone there or a door that is open
// is a state.
private fun detectorLook(kind: ControlKind?, isDetected: Boolean): CardLook =
    when {
        !isDetected -> CardLook.Inactive
        kind in hazardKinds -> CardLook.Warning
        else -> CardLook.Active
    }

private val hazardKinds =
    setOf(ControlKind.Moisture, ControlKind.Smoke, ControlKind.Gas, ControlKind.CarbonMonoxide, ControlKind.Safety)

// A robot vacuum out on the floor is active; one that is stuck wants attention.
private fun vacuumLook(phase: VacuumPhase): CardLook =
    when (phase) {
        VacuumPhase.Cleaning, VacuumPhase.Returning -> CardLook.Active
        VacuumPhase.Error -> CardLook.Warning
        VacuumPhase.Docked, VacuumPhase.Idle, VacuumPhase.Paused -> CardLook.Inactive
    }

// What TalkBack offers on the card besides opening it, as a tap in its sheet does it: a light or switch on or off, a
// scene activated with a confirming tick, a robot vacuum started or paused, a player played or paused. A lock or a
// garage door, which open only after a hold in their sheet, offers nothing of the kind.
@Composable
private fun action(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardAction.Tap? {
    val state = card.state
    val isOn = (state as? ControlState.Light)?.isOn ?: (state as? ControlState.Switch)?.isOn
    val haptics = rememberHaptics()
    return when {
        card.type == CardType.Media -> {
            mediaAction(card, onSend)
        }

        card.type == CardType.Scene -> {
            CardAction.Tap(glyph = Glyph.Play, description = stringResource(R.string.card_activate, card.name)) {
                haptics.confirm()
                onSend(Command.Run(card.controls), true)
            }
        }

        isOn != null -> {
            CardAction.Tap(
                glyph = Glyph.Power,
                description = stringResource(if (isOn) R.string.card_turn_off else R.string.card_turn_on, card.name),
            ) {
                haptics.toggle(!isOn)
                onSend(if (isOn) Command.TurnOff(card.controls) else Command.TurnOn(card.controls), true)
            }
        }

        state is ControlState.Vacuum -> {
            vacuumAction(card, state.phase, onSend)
        }

        else -> {
            null
        }
    }
}

// A robot vacuum starts and pauses; on its way home or stuck, it offers only its sheet.
@Composable
private fun vacuumAction(card: CardUiState, phase: VacuumPhase, onSend: (Command, Boolean) -> Unit): CardAction.Tap? {
    val haptics = rememberHaptics()
    val action = vacuumTap(phase, card.capabilities.vacuumActions) ?: return null
    return CardAction.Tap(glyph = vacuumGlyph(action), description = stringResource(tapText(action), card.name)) {
        haptics.toggle(action == VacuumAction.Start)
        onSend(Command.Vacuum(card.controls, action), true)
    }
}

private fun tapText(action: VacuumAction): Int =
    when (action) {
        VacuumAction.Pause -> R.string.card_pause
        VacuumAction.Stop -> R.string.card_stop
        VacuumAction.ReturnHome -> R.string.card_dock
        VacuumAction.Start, VacuumAction.Locate, VacuumAction.CleanSpot -> R.string.card_start
    }

// A speaker or TV plays and pauses, as its player does.
@Composable
private fun mediaAction(card: CardUiState, onSend: (Command, Boolean) -> Unit): CardAction.Tap {
    val player = card.player()
    val haptics = rememberHaptics()
    return CardAction.Tap(
        glyph = if (player.isPlaying) Glyph.Pause else Glyph.Play,
        description = stringResource(if (player.isPlaying) R.string.card_pause else R.string.card_play, card.name),
    ) {
        haptics.toggle(!player.isPlaying)
        onSend(playPause(player), true)
    }
}

// A speaker or TV is the full-width media card of Music, named and placed as its card is.
private fun CardUiState.player(): PlayerUiState =
    PlayerUiState(
        id = main,
        name = name,
        room = roomName,
        kind = kind,
        media = state as? ControlState.Media,
        capabilities = capabilities,
        remote = null,
        isPending = isPending,
        error = error,
        subjects = subjects,
    )
