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

/** The keys of the calls a control follows without having reached what they expect. */
internal fun Commands.following(): Set<Long> = entries.filter { it.followed.isNotEmpty() }.mapTo(mutableSetOf()) { it.key }

/** Held calls that can be written now: none of their targets has a call in flight. */
internal fun Commands.writable(): List<CommandEntry> {
    val inFlight = entries.filter { it.isInFlight }.flatMapTo(mutableSetOf()) { it.call.targets }
    return entries.filter { entry -> entry.isHeld && entry.call.targets.none { it in inFlight } }
}

/**
 * A tap: offline it fails at once; otherwise its expectation shows, and it replaces an earlier held call. It builds on
 * what the cards show, the expectations of the commands before it among that, and stands for those commands from then
 * on: only the last command to a control is expected of it, so that a lamp that reports one brightness for several set
 * in a row fails none of them. The players a join takes in are pending with its call.
 */
internal fun Commands.sent(input: HomeInput.Sent, reported: Map<ControlId, ControlState>): Commands {
    val calls = input.calls
    val targets = calls.flatMap { it.targets }.toSet()
    val others = calls.firstOrNull()?.run { command.affected - targets }.orEmpty()
    val covered = targets + others
    val key = calls.firstOrNull()?.key
    return when {
        key == null -> {
            this
        }

        input.isOffline -> {
            val failed = covered.associateWith { ErrorEntry(CommandError.NotConnected, key, null) }
            copy(errors = errors + failed)
        }

        else -> {
            val shown = expectations().let { if (it.isEmpty()) reported else reported + it }
            val first = calls.first().toEntry(shown, input.at, others)
            val sent = listOf(first) + calls.drop(1).map { it.toEntry(shown, input.at) }
            Commands(entries.mapNotNull { it.without(targets, covered) } + sent, errors - covered)
        }
    }
}

internal fun Commands.written(key: Long, messageId: Int): Commands =
    copy(entries = entries.map { if (it.key == key) it.copy(messageId = messageId) else it })

/**
 * An answer confirms what it caused and what stands as expected already; a refusal ends the call with its reason,
 * even after a change was attributed, but for the controls a later command stands for.
 */
internal fun Commands.answered(
    answer: HomeInput.Answered,
    reported: Map<ControlId, ControlState>,
    contexts: (ControlId) -> ContextJson?,
): Commands {
    val entry = entries.find { it.messageId == answer.messageId }
    return when {
        entry == null -> {
            this
        }

        !answer.isSuccess -> {
            val rejected = CommandError.Rejected(answer.refusal)
            val later = entries.takeLastWhile { it !== entry }.flatMapTo(mutableSetOf()) { it.covered }
            Commands(entries - entry, errors + (entry.covered - later).associateWith { entry.error(rejected, it) })
        }

        else -> {
            val answered = entry.copy(isAnswered = true, contextId = answer.contextId)
            replace(old = entry, new = answered.checked(answered.pending, reported, contexts))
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
            entry.checked(changed, reported, contexts).takeUnless { it.isAnswered && it.pending.isEmpty() }
        }
    val cleared =
        errors.filterNot { (control, error) ->
            control in changed && error.expectation.isReachedIn(control, reported, error.command)
        }
    return Commands(updated, cleared)
}

/**
 * The confirmation window after a successful answer is over. A player may report its new position only when it next
 * polls, so a seek it has not reported yet ends without an error, as does a control that followed the call to another
 * value than the one expected.
 */
internal fun Commands.windowOver(key: Long, reported: Map<ControlId, ControlState>): Commands {
    val entry = entries.find { it.key == key } ?: return this
    val isChecked = entry.call.command !is Command.Seek
    val unmoved = entry.pending - entry.followed
    val noEffect = unmoved.filter { isChecked && it in entry.expectations && !entry.isReachedIn(it, reported) }
    return Commands(entries - entry, errors + noEffect.associateWith { entry.error(CommandError.NoEffect, it) })
}

/**
 * The controls that followed a call without reaching what it expects have had their time to arrive: they show what
 * they report from now on.
 */
internal fun Commands.settled(key: Long): Commands {
    val entry = entries.find { it.key == key && it.followed.isNotEmpty() } ?: return this
    return replace(old = entry, new = entry.copy(pending = entry.pending - entry.followed, followed = emptySet()))
}

/** Written, and neither answered nor confirmed in time. The entry stays for a late refusal. */
internal fun Commands.timedOut(key: Long): Commands {
    val entry = entries.find { it.key == key && it.isInFlight } ?: return this
    return Commands(
        replace(old = entry, new = entry.copy(isTimedOut = true, pending = emptySet())).entries,
        errors + entry.pending.associateWith { entry.error(CommandError.TimedOut, it) },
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

private fun Call.toEntry(
    reported: Map<ControlId, ControlState>,
    at: Long,
    others: List<ControlId> = emptyList(),
): CommandEntry {
    val covered = (targets + others).toSet()
    val expectations = covered.associateWith { command.expect(it, reported, at) }
    return CommandEntry(call = this, pending = covered, expectations = expectations.filterNotNullValues())
}

private fun CommandEntry.error(error: CommandError, control: ControlId): ErrorEntry =
    ErrorEntry(error = error, key = key, expectation = expectations[control], command = call.command)

// A newer command to [targets], which changes [covered], takes its targets from an earlier call that is still held, and
// from a written one all it still waited for among what the newer one changes.
private fun CommandEntry.without(targets: Set<ControlId>, covered: Set<ControlId>): CommandEntry? {
    val left = call.targets - targets
    val waiting = copy(pending = pending - covered, expectations = expectations - covered, followed = followed - covered)
    return when {
        !isHeld -> waiting.takeUnless { it.isAnswered && it.pending.isEmpty() }
        left.isEmpty() -> null
        else -> waiting.copy(call = call.copy(targets = left))
    }
}

/**
 * The call after the reports of [changed] controls: a control that reports what was expected is confirmed, and so is
 * one the call changed. A lamp sent to a brightness or a colour reports the steps of its fade, and the values set just
 * before, in the call's name too: it is only [CommandEntry.followed] until it arrives.
 */
private fun CommandEntry.checked(
    changed: Collection<ControlId>,
    reported: Map<ControlId, ControlState>,
    contexts: (ControlId) -> ContextJson?,
): CommandEntry {
    val reached = pending.filterTo(mutableSetOf()) { it in changed && isReachedIn(it, reported) }
    val caused = pending.filterTo(mutableSetOf()) { it in changed && it !in reached && isCausing(contexts(it)) }
    val following = if (call.command.isSetOnTheWay) caused else emptySet()
    return copy(pending = pending - reached - (caused - following), followed = followed - reached + following)
}

// A lamp's brightness, colour or colour temperature: it may fade there, and several are set in a row under a finger.
private val Command.isSetOnTheWay: Boolean
    get() = this is Command.SetBrightness || this is Command.SetColour || this is Command.SetColourTemperature

private fun CommandEntry.lost(): ErrorEntry =
    ErrorEntry(error = CommandError.ConnectionLost, key = key, expectation = null)

// A group changes in steps, and the leader's state can be written for the call before its group is: only the group
// reached confirms a join or a leave.
private fun CommandEntry.isCausing(context: ContextJson?): Boolean =
    contextId != null &&
        context != null &&
        (context.id == contextId || context.parentId == contextId) &&
        call.command !is Command.Join &&
        call.command !is Command.Unjoin

private fun CommandEntry.isReachedIn(control: ControlId, reported: Map<ControlId, ControlState>): Boolean =
    expectations[control].isReachedIn(control, reported, call.command)

private fun ControlState?.isReachedIn(
    control: ControlId,
    reported: Map<ControlId, ControlState>,
    command: Command?,
): Boolean {
    val state = reported[control]
    return this != null && state != null && isReachedBy(state, command)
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

// Whether the reported state is what this expectation of [command] asked for, allowing for the server's rounding.
private fun ControlState.isReachedBy(reported: ControlState, command: Command?): Boolean =
    when (this) {
        is ControlState.Light -> reported is ControlState.Light && reported.hasLightOf(this)
        is ControlState.Cover -> reported is ControlState.Cover && reported.hasPositionOf(this)
        is ControlState.Lock -> reported is ControlState.Lock && reported.phase in phase.reachedBy()
        is ControlState.Climate -> reported is ControlState.Climate && reported.hasTargetOf(this)
        is ControlState.Media -> reported is ControlState.Media && reported.hasPlaybackOf(this, command)
        is ControlState.Vacuum -> reported is ControlState.Vacuum && reported.hasRunOf(this)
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

// A robot vacuum sent home may be home before it is seen on its way.
private fun ControlState.Vacuum.hasRunOf(expected: ControlState.Vacuum): Boolean {
    val isHome = expected.phase == VacuumPhase.Returning && phase == VacuumPhase.Docked
    return fanSpeed == expected.fanSpeed && (phase == expected.phase || isHome)
}

private fun ControlState.Cover.hasPositionOf(expected: ControlState.Cover): Boolean =
    phase == expected.phase && (expected.position == null || position.isAbout(expected.position))

private fun ControlState.Climate.hasTargetOf(expected: ControlState.Climate): Boolean =
    isOn == expected.isOn &&
        (expected.targetTemperature == null || targetTemperature == expected.targetTemperature) &&
        (expected.mode == null || mode == expected.mode)

// Only what the command changes counts: a player that joins or leaves a group plays what the group plays, or stops,
// and one turned on may resume. A player that is off reports neither volume nor source, so a change to either cannot
// fail it.
@Suppress("ElseCaseInsteadOfExhaustiveWhen") // Of the rest, only play, pause and turning off expect a player's state.
private fun ControlState.Media.hasPlaybackOf(expected: ControlState.Media, command: Command?): Boolean =
    when (command) {
        is Command.Join, is Command.Unjoin -> group.toSet() == expected.group.toSet()
        is Command.TurnOn -> phase != MediaPhase.Off
        is Command.SetVolume -> phase == MediaPhase.Off || volume.isAboutVolume(command.volume)
        is Command.SetMuted -> phase == MediaPhase.Off || isMuted == command.isMuted
        is Command.SelectSource -> phase == MediaPhase.Off || source == command.source
        is Command.Seek -> phase == MediaPhase.Off || hasPositionOf(expected)
        else -> phase == expected.phase
    }

// Where the player reports itself as of the moment of the seek: near the position sought.
private fun ControlState.Media.hasPositionOf(expected: ControlState.Media): Boolean {
    val sought = expected.position
    val reached = expected.positionAt?.let { elapsedAt(it) }
    return sought != null && reached != null && abs(reached - sought) <= SEEK_ROUNDING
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

// Seconds: a player reports whole seconds, and the phone's clock and the server's differ a little.
private const val SEEK_ROUNDING = 2.0
private const val FULL_PERCENT = 100
