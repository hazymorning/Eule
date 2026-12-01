package io.github.hazymorning.zuhause.haclient

/** Everything of a home except states. A new instance means the structure changed. */
internal data class Structure(
    val name: String = "",
    val language: String = "",
    val levels: List<Level> = emptyList(),
    val rooms: List<Room> = emptyList(),
    val devices: List<Device> = emptyList(),
    val controls: Map<ControlId, Control> = emptyMap(),
    val weatherCandidates: List<ControlId> = emptyList(),
)

/** This structure with everything of [newer] added or replaced, and nothing removed. */
internal fun Structure.mergedWith(newer: Structure): Structure =
    Structure(
        name = newer.name.ifEmpty { name },
        language = newer.language.ifEmpty { language },
        levels = levels.mergedWith(newer.levels) { it.id },
        rooms = rooms.mergedWith(newer.rooms) { it.id },
        devices = devices.mergedWith(newer.devices) { it.id },
        controls = controls + newer.controls,
        weatherCandidates = (weatherCandidates + newer.weatherCandidates).distinct().sortedBy { it.value },
    )

private fun <T, K> List<T>.mergedWith(newer: List<T>, key: (T) -> K): List<T> {
    val replaced = newer.associateBy(key)
    val kept = map { replaced[key(it)] ?: it }
    val keys = kept.map(key).toSet()
    return kept + newer.filter { key(it) !in keys }
}
