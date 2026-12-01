package io.github.hazymorning.zuhause.haclient

import kotlinx.serialization.Serializable

/** The stored shape of the last known state: the structure and the reported states, never pending ones. */
@Serializable
@ConsistentCopyVisibility
public data class HomeRecord internal constructor(
    internal val version: Int,
    internal val name: String,
    internal val language: String,
    internal val levels: List<Level>,
    internal val rooms: List<Room>,
    internal val devices: List<Device>,
    internal val controls: List<Control>,
    internal val weatherCandidates: List<ControlId>,
    internal val states: Map<ControlId, ControlState>,
    internal val weather: Weather?,
    /** Wall-clock time of the record, in epoch milliseconds. */
    public val savedAt: Long,
) {
    internal fun toHome(): Home? {
        val structure =
            Structure(
                name = name,
                language = language,
                levels = levels,
                rooms = rooms,
                devices = devices,
                controls = controls.associateBy { it.id },
                weatherCandidates = weatherCandidates,
            )
        return if (version == RECORD_VERSION) {
            Home(
                structure = structure,
                reported = states,
                weather = weather,
            )
        } else {
            null
        }
    }
}

internal fun Home.toRecord(savedAt: Long): HomeRecord =
    HomeRecord(
        version = RECORD_VERSION,
        name = name,
        language = language,
        levels = levels,
        rooms = rooms,
        devices = devices,
        controls = controls.values.toList(),
        weatherCandidates = weatherCandidates,
        states = reported,
        weather = weather,
        savedAt = savedAt,
    )

private const val RECORD_VERSION = 1
