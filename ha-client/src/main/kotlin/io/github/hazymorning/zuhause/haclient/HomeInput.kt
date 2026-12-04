package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.AreaJson
import io.github.hazymorning.zuhause.haclient.protocol.ConfigJson
import io.github.hazymorning.zuhause.haclient.protocol.DeviceJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityChangesJson
import io.github.hazymorning.zuhause.haclient.protocol.EntityJson
import io.github.hazymorning.zuhause.haclient.protocol.FloorJson
import io.github.hazymorning.zuhause.haclient.protocol.ForecastJson
import io.github.hazymorning.zuhause.haclient.protocol.changedBy
import io.github.hazymorning.zuhause.haclient.protocol.expand

/** Everything that changes a [Home]. Each goes through [Home.apply]. */
internal sealed interface HomeInput {
    /** A full load: the config, the lists and the state snapshot. Authoritative once the server is running. */
    data class Loaded(val source: Source) : HomeInput

    /** A list or the config fetched again; null fields are unchanged. */
    data class Fetched(
        val config: ConfigJson? = null,
        val floors: List<FloorJson>? = null,
        val areas: List<AreaJson>? = null,
        val devices: List<DeviceJson>? = null,
        val entities: List<EntityJson>? = null,
    ) : HomeInput

    data class StatesChanged(val changes: EntityChangesJson) : HomeInput

    data class ForecastReceived(val type: String, val forecast: List<ForecastJson>) : HomeInput

    /** What happens to commands: sent, written, answered, confirmed, settled, timed out, dropped or lost. */
    sealed interface CommandInput : HomeInput

    /** [at] is when the calls were sent, in epoch milliseconds: a player's position is expected as of then. */
    data class Sent(val calls: List<Call>, val isOffline: Boolean, val at: Long) : CommandInput

    data class Written(val key: Long, val messageId: Int) : CommandInput

    data class Answered(val messageId: Int, val isSuccess: Boolean, val contextId: String?, val refusal: String?) :
        CommandInput

    data class WindowOver(val key: Long) : CommandInput

    data class Settled(val key: Long) : CommandInput

    data class TimedOut(val key: Long) : CommandInput

    data class LateAnswerOver(val key: Long) : CommandInput

    data class HoldOver(val key: Long) : CommandInput

    data class ErrorExpired(val control: ControlId, val key: Long) : CommandInput

    data object ConnectionLost : CommandInput
}

/** The home after [input]; this same instance when nothing changed. Pure: it may run more than once per input. */
internal fun Home.apply(input: HomeInput): Home =
    when (input) {
        is HomeInput.Loaded -> loaded(input.source.copy(forecasts = source.forecasts))
        is HomeInput.Fetched -> loaded(source.with(input))
        is HomeInput.StatesChanged -> statesChanged(input.changes)
        is HomeInput.ForecastReceived -> forecastReceived(input)
        is HomeInput.CommandInput -> with(commandsAfter(input))
    }

private fun Home.commandsAfter(input: HomeInput.CommandInput): Commands =
    when (input) {
        is HomeInput.Sent -> commands.sent(input, reported)
        is HomeInput.Written -> commands.written(input.key, input.messageId)
        is HomeInput.Answered -> commands.answered(input, reported, ::contextOf)
        is HomeInput.WindowOver -> commands.windowOver(input.key, reported)
        is HomeInput.Settled -> commands.settled(input.key)
        is HomeInput.TimedOut -> commands.timedOut(input.key)
        is HomeInput.LateAnswerOver -> commands.lateAnswerOver(input.key)
        is HomeInput.HoldOver -> commands.holdOver(input.key)
        is HomeInput.ErrorExpired -> commands.errorExpired(input.control, input.key)
        HomeInput.ConnectionLost -> commands.connectionLost()
    }

private fun Source.with(fetched: HomeInput.Fetched): Source =
    copy(
        config = fetched.config ?: config,
        floors = fetched.floors ?: floors,
        areas = fetched.areas ?: areas,
        devices = fetched.devices ?: devices,
        entities = fetched.entities ?: entities,
    )

private fun Home.forecastReceived(input: HomeInput.ForecastReceived): Home {
    val newSource = source.copy(forecasts = source.forecasts + (input.type to input.forecast))
    val newWeather = newSource.toWeather(weatherControls.firstOrNull(), weather)
    return Home(
        structure = structure,
        reported = reported,
        weather = newWeather,
        source = newSource,
        commands = commands,
    )
}

// A running server's lists are authoritative: what is missing is removed. While it starts, they are partial, so
// they only add and replace.
private fun Home.loaded(newSource: Source): Home {
    val derived = newSource.toStructure()
    val merged = if (newSource.isRunning) derived else structure.mergedWith(derived)
    val newStructure = if (merged == structure) structure else merged
    val zone = newSource.zone
    val states = newSource.states.mapKeys { ControlId(it.key) }.mapValues { it.value.toControlState(zone) }
    val known = if (newSource.isRunning) states else reported + states
    val newReported = known + regrouped(known, newSource.states, newStructure.controls)
    val home =
        Home(
            structure = newStructure,
            reported = newReported,
            weather = newSource.toWeather(newStructure.weatherControls.firstOrNull(), weather),
            source = newSource,
            commands = commands,
        )
    val newCommands = commands.reported(states.keys, newReported, home::contextOf).keeping(newStructure.controls)
    return home.with(newCommands)
}

private fun Home.statesChanged(changes: EntityChangesJson): Home {
    val states = source.states.toMutableMap()
    var isStructural = false
    for ((id, compressed) in changes.a) {
        val new = compressed.expand(id)
        isStructural = isStructural || states[id]?.let { isStructuralChange(old = it, new = new) } ?: true
        states[id] = new
    }
    for ((id, diff) in changes.c) {
        val old = states[id] ?: continue
        val new = old.changedBy(diff)
        isStructural = isStructural || isStructuralChange(old = old, new = new)
        states[id] = new
    }
    val removed = if (source.isRunning) changes.r.filter { states.remove(it) != null } else emptyList()
    val newSource = source.copy(states = states)
    if (isStructural || removed.isNotEmpty()) return loaded(newSource)
    val zone = newSource.zone
    val updated =
        (changes.a.keys + changes.c.keys)
            .filter { it in states }
            .associate { ControlId(it) to states.getValue(it).toControlState(zone) }
    // A player's group can change with another player's report.
    val regrouped = regrouped(reported + updated, states, controls)
    val newReported = reported + updated + regrouped
    val changed = updated.keys + regrouped.keys
    val weatherControl = weatherControls.firstOrNull()
    val home =
        Home(
            structure = structure,
            reported = newReported,
            weather = if (weatherControl in changed) newSource.toWeather(weatherControl, weather) else weather,
            source = newSource,
            commands = commands,
        )
    return home.with(commands.reported(changed, newReported, home::contextOf))
}

private fun Home.contextOf(control: ControlId) = source.states[control.value]?.context

private fun Home.with(newCommands: Commands): Home =
    if (newCommands == commands) {
        this
    } else {
        Home(structure = structure, reported = reported, weather = weather, source = source, commands = newCommands)
    }
