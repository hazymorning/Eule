@file:Suppress("TooManyFunctions") // One rule set for commands; spread over files, it could not be read as one.

package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.ContextJson
import kotlin.math.abs

/** The calls on their way and the command errors. */
internal data class Commands(
    val entries: List<CommandEntry> = emptyList(),
    val errors: Map<ControlId, ErrorEntry> = emptyMap(),
)

internal fun Commands.expectations(): Map<ControlId, ControlState> =
    entries
        .flatMap { entry -> entry.pending.mapNotNull { control -> entry.expectations[control]?.let { control to it } } }
        .toMap()

internal fun Commands.pending(): Set<ControlId> = entries.flatMapTo(mutableSetOf()) { it.pending }

/** Held calls that can be written now: none of their targets has a call in flight. */
internal fun Commands.writable(): List<CommandEntry> {
    val inFlight = entries.filter { it.isInFlight }.flatMapTo(mutableSetOf()) { it.call.targets }
    return entries.filter { entry -> entry.isHeld && entry.call.targets.none { it in inFlight } }
}

/** A tap: offline it fails at once; otherwise its expectation shows, and it replaces an earlier held call. */
internal fun Commands.sent(calls: List<Call>, isOffline: Boolean, reported: Map<ControlId, ControlState>): Commands {
    val targets = calls.flatMap { it.targets }.toSet()
    val key = calls.firstOrNull()?.key
    return when {
        key == null -> {
            this
        }

        isOffline -> {
            copy(errors = errors + targets.associateWith { ErrorEntry(CommandError.NotConnected, key, null) })
        }

        else -> {
            Commands(
                entries.mapNotNull { it.without(targets) } + calls.map { it.toEntry(reported) },
                errors - targets,
            )
        }
    }
}

internal fun Commands.written(key: Long, messageId: Int): Commands =
    copy(entries = entries.map { if (it.key == key) it.copy(messageId = messageId) else it })

/** An answer confirms what it caused; a refusal ends the call with its reason, even after a change was attributed. */
internal fun Commands.answered(answer: HomeInput.Answered, contexts: (ControlId) -> ContextJson?): Commands {
    val entry = entries.find { it.messageId == answer.messageId }
    return when {
        entry == null -> {
            this
        }

        !answer.isSuccess -> {
            val rejected = CommandError.Rejected(answer.refusal)
            Commands(
                entries - entry,
                errors + entry.call.targets.associateWith { ErrorEntry(rejected, entry.key, entry.expectations[it]) },
            )
        }

        else -> {
            val answered = entry.copy(isAnswered = true, contextId = answer.contextId)
            val confirmed = answered.pending.filter { answered.isCausing(contexts(it)) }.toSet()
            replace(old = entry, new = answered.copy(pending = answered.pending - confirmed))
        }
    }
}

/** Confirms calls and clears errors once the reported states of [changed] controls reach what was expected. */
internal fun Commands.reported(
    changed: Collection<ControlId>,
    reported: Map<ControlId, ControlState>,
    contexts: (ControlId) -> ContextJson?,
): Commands {
    val updated =
        entries.mapNotNull { entry ->
            val confirmed =
                entry.pending.filter { control ->
                    control in changed &&
                        (
                            entry.isCausing(
                                contexts(control),
                            ) ||
                                entry.expectations[control].isReachedIn(control, reported)
                            )
                }
            entry.copy(pending = entry.pending - confirmed.toSet()).takeUnless { it.isAnswered && it.pending.isEmpty() }
        }
    val cleared =
        errors.filterNot { (control, error) ->
            control in changed &&
                error.expectation.isReachedIn(
                    control,
                    reported,
                )
        }
    return Commands(updated, cleared)
}

/** The confirmation window after a successful answer is over. */
internal fun Commands.windowOver(key: Long, reported: Map<ControlId, ControlState>): Commands {
    val entry = entries.find { it.key == key } ?: return this
    val noEffect =
        entry.pending.filter { control ->
            val expected = entry.expectations[control]
            expected != null && !expected.isReachedIn(control, reported)
        }
    return Commands(
        entries - entry,
        errors + noEffect.associateWith { ErrorEntry(CommandError.NoEffect, key, entry.expectations[it]) },
    )
}

/** Written, and neither answered nor confirmed in time. The entry stays for a late refusal. */
internal fun Commands.timedOut(key: Long): Commands {
    val entry = entries.find { it.key == key && it.isInFlight } ?: return this
    return Commands(
        replace(old = entry, new = entry.copy(isTimedOut = true, pending = emptySet())).entries,
        errors + entry.pending.associateWith { ErrorEntry(CommandError.TimedOut, key, entry.expectations[it]) },
    )
}

internal fun Commands.lateAnswerOver(key: Long): Commands =
    copy(entries = entries.filterNot { it.key == key && it.isTimedOut })

/** A held call not written within the hold is dropped unwritten. */
internal fun Commands.holdOver(key: Long): Commands {
    val entry = entries.find { it.key == key && it.isHeld } ?: return this
    return Commands(
        entries - entry,
        errors + entry.pending.associateWith { ErrorEntry(CommandError.NotConnected, key, null) },
    )
}

internal fun Commands.errorExpired(control: ControlId, key: Long): Commands =
    if (errors[control]?.key == key) copy(errors = errors - control) else this

/** The socket closed: written calls without an answer may or may not have happened; answered ones end silently. */
internal fun Commands.connectionLost(): Commands {
    val lost = entries.filter { it.isInFlight }
    val lostErrors = lost.flatMap { entry -> entry.pending.map { control -> control to entry.lost() } }
    return Commands(entries.filter { it.isHeld }, errors + lostErrors)
}

/** Pending calls and errors of controls the server no longer has end with them. */
internal fun Commands.keeping(controls: Map<ControlId, Control>): Commands =
    Commands(
        entries.mapNotNull { entry ->
            entry
                .copy(pending = entry.pending.filterTo(mutableSetOf()) { it in controls })
                .takeUnless { it.pending.isEmpty() && it.isHeld }
        },
        errors.filterKeys { it in controls },
    )

private fun Call.toEntry(reported: Map<ControlId, ControlState>): CommandEntry {
    val expectations = targets.associateWith { command.expect(it, reported[it]) }
    return CommandEntry(call = this, pending = targets.toSet(), expectations = expectations.filterNotNullValues())
}

// A newer command takes its targets from an earlier one that is still held.
private fun CommandEntry.without(targets: Set<ControlId>): CommandEntry? {
    val left = call.targets - targets
    return when {
        !isHeld -> this
        left.isEmpty() -> null
        else -> copy(call = call.copy(targets = left), pending = pending - targets)
    }
}

private fun CommandEntry.lost(): ErrorEntry =
    ErrorEntry(error = CommandError.ConnectionLost, key = key, expectation = null)

private fun CommandEntry.isCausing(context: ContextJson?): Boolean =
    contextId != null && context != null && (context.id == contextId || context.parentId == contextId)

private fun ControlState?.isReachedIn(control: ControlId, reported: Map<ControlId, ControlState>): Boolean {
    val state = reported[control]
    return this != null && state != null && isReachedBy(state)
}

private fun Commands.replace(old: CommandEntry, new: CommandEntry): Commands =
    copy(
        entries =
        entries.mapNotNull { entry ->
            if (entry !== old) entry else new.takeUnless { it.isAnswered && it.pending.isEmpty() }
        },
    )

private fun <K, V : Any> Map<K, V?>.filterNotNullValues(): Map<K, V> =
    entries.mapNotNull { (key, value) -> value?.let { key to it } }.toMap()

// Whether the reported state is what this expectation asked for, allowing for the server's rounding.
private fun ControlState.isReachedBy(reported: ControlState): Boolean =
    when (this) {
        is ControlState.Light -> reported is ControlState.Light && reported.hasLightOf(this)
        is ControlState.Cover -> reported is ControlState.Cover && reported.hasPositionOf(this)
        is ControlState.Lock -> reported is ControlState.Lock && reported.phase in phase.reachedBy()
        is ControlState.Climate -> reported is ControlState.Climate && reported.hasTargetOf(this)
        is ControlState.Media -> reported is ControlState.Media && reported.hasPlaybackOf(this)
        is ControlState.Switch, is ControlState.Detector, is ControlState.Value -> reported == this
        is ControlState.Calendar, ControlState.Unavailable, ControlState.Unknown -> reported == this
    }

// An off light matches an off expectation whatever else it reports; an on light must match what was set.
private fun ControlState.Light.hasLightOf(expected: ControlState.Light): Boolean {
    val isBrightnessReached = expected.brightness == null || brightness.isAbout(expected.brightness)
    val isColourReached = expected.colour == null || colour?.isAbout(expected.colour) == true
    val kelvin = expected.colourTemperature
    val isTemperatureReached = kelvin == null || colourTemperature.isAboutKelvin(kelvin)
    val isSetReached = isBrightnessReached && isColourReached && isTemperatureReached
    return isOn == expected.isOn && (!isOn || isSetReached)
}

private fun ControlState.Cover.hasPositionOf(expected: ControlState.Cover): Boolean =
    phase == expected.phase && (expected.position == null || position.isAbout(expected.position))

private fun ControlState.Climate.hasTargetOf(expected: ControlState.Climate): Boolean =
    isOn == expected.isOn &&
        (expected.targetTemperature == null || targetTemperature == expected.targetTemperature) &&
        (expected.mode == null || mode == expected.mode)

// A player that is off reports neither volume nor source, and one turned on reports what it has: such values, unknown
// to the expectation, cannot fail it.
private fun ControlState.Media.hasPlaybackOf(expected: ControlState.Media): Boolean {
    val isVolumeReached = expected.volume == null || volume.isAboutVolume(expected.volume)
    val isMutedReached = expected.isMuted == null || isMuted == expected.isMuted
    val isSourceReached = expected.source == null || source == expected.source
    val isOnReached = isVolumeReached && isMutedReached && isSourceReached && group.toSet() == expected.group.toSet()
    return phase == expected.phase && (phase == MediaPhase.Off || isOnReached)
}

private fun LockPhase.reachedBy(): Set<LockPhase> =
    when (this) {
        LockPhase.Locking -> setOf(LockPhase.Locking, LockPhase.Locked)
        LockPhase.Unlocking -> setOf(LockPhase.Unlocking, LockPhase.Unlocked)
        LockPhase.Opening -> setOf(LockPhase.Opening, LockPhase.Open)
        LockPhase.Locked, LockPhase.Unlocked, LockPhase.Jammed, LockPhase.Open -> setOf(this)
    }

private fun Int?.isAbout(target: Int): Boolean = this != null && abs(this - target) <= ROUNDING

private fun Double?.isAboutVolume(target: Double): Boolean = this != null && abs(this - target) <= VOLUME_ROUNDING

private fun Int?.isAboutKelvin(target: Int): Boolean =
    this != null && abs(this - target) <= target * KELVIN_ROUNDING_PERCENT / FULL_PERCENT

private fun Colour.isAbout(other: Colour): Boolean =
    abs(hue - other.hue) <= COLOUR_TOLERANCE && abs(saturation - other.saturation) <= COLOUR_TOLERANCE

// The server keeps brightness in 255 steps and colour temperature in mireds, and a player its volume in steps of its
// own, so a value set comes back rounded.
private const val ROUNDING = 1
private const val COLOUR_TOLERANCE = 1.0
private const val KELVIN_ROUNDING_PERCENT = 2
private const val VOLUME_ROUNDING = 0.02
private const val FULL_PERCENT = 100
