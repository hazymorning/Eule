package io.github.hazymorning.zuhause.card

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.component.ClimateActivity
import io.github.hazymorning.zuhause.design.component.ClimateCard
import io.github.hazymorning.zuhause.design.component.CoverCard
import io.github.hazymorning.zuhause.design.component.GenericCard
import io.github.hazymorning.zuhause.design.component.LightCard
import io.github.hazymorning.zuhause.design.component.LockCard
import io.github.hazymorning.zuhause.design.component.LockPosition
import io.github.hazymorning.zuhause.design.component.MediaCard
import io.github.hazymorning.zuhause.design.component.Playback
import io.github.hazymorning.zuhause.design.component.SceneCard
import io.github.hazymorning.zuhause.design.component.SwitchCard
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlKind
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.CoverPhase
import io.github.hazymorning.zuhause.haclient.LockPhase
import io.github.hazymorning.zuhause.haclient.MediaPhase

@Composable
internal fun LightCardOf(parts: CardParts) {
    val card = parts.card
    val light = card.state as? ControlState.Light
    val capabilities = card.capabilities
    val brightness = light?.brightness.takeIf { light?.isOn == true } ?: 0
    LightCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        isOn = light?.isOn,
        brightness = brightness.takeIf { capabilities.canSetBrightness },
        hasDetails =
        capabilities.canSetBrightness || capabilities.canSetColour || capabilities.canSetColourTemperature,
        onToggle = { parts.toggle(light?.isOn) },
        onBrightnessChange = { parts.onSend(Command.SetBrightness(card.controls, it), false) },
        onBrightnessChangeFinished = { parts.send(Command.SetBrightness(card.controls, it)) },
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun SwitchCardOf(parts: CardParts) {
    val card = parts.card
    val isOn = (card.state as? ControlState.Switch)?.isOn
    SwitchCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        isOn = isOn,
        watts = null,
        onToggle = { parts.toggle(isOn) },
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun ClimateCardOf(parts: CardParts) {
    val card = parts.card
    val climate = card.state as? ControlState.Climate
    val steps = rememberClimateSteps(climate?.targetTemperature, card.controls, parts.onSend)
    ClimateCard(
        name = card.name,
        size = card.size,
        activity = climateActivity(climate),
        current = climate?.temperature,
        target = steps.target,
        targetHigh = null,
        onOpenDetails = parts::openDetails,
        onWarmer = steps.onWarmer,
        onCooler = steps.onCooler,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending || steps.isStepping,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun CoverCardOf(parts: CardParts) {
    val card = parts.card
    val cover = card.state as? ControlState.Cover
    CoverCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        position = cover?.position,
        isOpen = cover?.let { it.phase != CoverPhase.Closed },
        isOpening = cover?.phase == CoverPhase.Opening,
        isClosing = cover?.phase == CoverPhase.Closing,
        isHoldSurface = card.kind == ControlKind.GarageDoor,
        onOpen = { parts.send(Command.Open(card.controls)) },
        onClose = { parts.send(Command.Close(card.controls)) },
        onStop = { parts.send(Command.Stop(card.controls)) },
        onOpenDetails = parts::openDetails,
        onOpenHoldConfirm = parts::openHoldConfirm,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun MediaCardOf(parts: CardParts) {
    val card = parts.card
    val media = card.state as? ControlState.Media
    MediaCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        playback =
        when (media?.phase) {
            MediaPhase.Playing -> Playback.Playing
            MediaPhase.Paused -> Playback.Paused
            MediaPhase.Idle -> Playback.Idle
            MediaPhase.Off, null -> Playback.Off
        },
        track = media?.title,
        artist = null,
        source = null,
        art = null,
        canTurnOn = media?.phase == MediaPhase.Off,
        onPlay = { parts.send(Command.Play(card.controls)) },
        onPause = { parts.send(Command.Pause(card.controls)) },
        onTurnOn = { parts.send(Command.TurnOn(card.controls)) },
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun SceneCardOf(parts: CardParts) {
    val card = parts.card
    SceneCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        isRunning = false,
        onRun = { parts.send(Command.Run(card.controls)) },
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun LockCardOf(parts: CardParts) {
    val card = parts.card
    LockCard(
        name = card.name,
        size = card.size,
        position = lockPosition((card.state as? ControlState.Lock)?.phase),
        needsCode = card.capabilities.needsCode,
        onLock = { parts.send(Command.Lock(card.controls)) },
        onUnlock = { parts.send(Command.Unlock(card.controls)) },
        onOpenHoldConfirm = parts::openHoldConfirm,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

@Composable
internal fun GenericCardOf(parts: CardParts) {
    val card = parts.card
    val isOn = (card.state as? ControlState.Switch)?.isOn
    GenericCard(
        name = card.name,
        icon = cardIcon(card),
        size = card.size,
        isOn = isOn,
        state = (card.state as? ControlState.Value)?.text,
        onToggle = { parts.toggle(isOn) },
        onOpenDetails = parts::openDetails,
        onOpenUnavailable = parts::openUnavailable,
        onEdit = null,
        modifier = parts.modifier,
        room = card.roomName,
        isPending = card.isPending,
        isError = card.isError,
        isUnavailable = parts.isUnavailable,
        isDisabled = parts.isDisabled,
    )
}

/** What a thermostat is doing: off, heating while its target is above the room, else idle. */
internal fun climateActivity(climate: ControlState.Climate?): ClimateActivity {
    val current = climate?.temperature
    val target = climate?.targetTemperature
    return when {
        climate?.isOn != true -> ClimateActivity.Off
        current != null && target != null && target > current -> ClimateActivity.Heating
        else -> ClimateActivity.Idle
    }
}

private fun lockPosition(phase: LockPhase?): LockPosition =
    when (phase) {
        LockPhase.Locked, null -> LockPosition.Locked
        LockPhase.Unlocked -> LockPosition.Unlocked
        LockPhase.Locking -> LockPosition.Locking
        LockPhase.Unlocking, LockPhase.Opening -> LockPosition.Unlocking
        LockPhase.Jammed -> LockPosition.Jammed
        LockPhase.Open -> LockPosition.Open
    }
