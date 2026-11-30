package proto

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

/** Home Assistant's compressed state, kept whole because diffs are partial. Writer-confined. */
data class RawState(val state: String, val attributes: Map<String, JsonElement>, val contextId: String?)

fun contextIdOf(element: JsonElement?): String? = when (element) {
    null -> null
    is JsonPrimitive -> element.contentOrNull
    is JsonObject -> element["id"]?.jsonPrimitive?.contentOrNull
    is JsonArray -> null
}

fun parseCompressed(json: JsonObject): RawState = RawState(
    state = json["s"]!!.jsonPrimitive.content,
    attributes = json["a"]?.jsonObject ?: emptyMap(),
    contextId = contextIdOf(json["c"]),
)

fun RawState.applyDiff(diff: JsonObject): RawState {
    val plus = diff["+"]?.jsonObject
    val minus = diff["-"]?.jsonObject
    var attributes = attributes
    plus?.get("a")?.let { attributes = attributes + it.jsonObject }
    minus?.get("a")?.let { keys -> attributes = attributes - keys.jsonArray.map { it.jsonPrimitive.content }.toSet() }
    return RawState(
        state = plus?.get("s")?.jsonPrimitive?.content ?: state,
        attributes = attributes,
        contextId = contextIdOf(plus?.get("c")) ?: contextId,
    )
}

fun controlState(entityId: String, raw: RawState): ControlState = when (raw.state) {
    "unavailable" -> ControlState.Unavailable
    "unknown" -> ControlState.Unknown
    else -> when (entityId.substringBefore('.')) {
        "light", "switch", "fan", "input_boolean" ->
            if (raw.state == "on") {
                ControlState.On(
                    brightness = raw.attributes["brightness"]?.jsonPrimitive?.intOrNull,
                    colourTemperatureKelvin = raw.attributes["color_temp_kelvin"]?.jsonPrimitive?.intOrNull,
                )
            } else {
                ControlState.Off
            }
        else -> ControlState.Value(raw.state, raw.attributes["unit_of_measurement"]?.jsonPrimitive?.contentOrNull)
    }
}

/**
 * The live model as the client would hold it: structure in one snapshot state, one cell per
 * control. All mutating functions run on the single writer.
 */
class LiveHome {
    var home: Home by mutableStateOf(Home(emptyList(), emptyList(), emptyList()))
        private set
    private val cells = mutableStateMapOf<ControlId, LiveControl>()
    private val raw = HashMap<String, RawState>()

    fun control(id: ControlId): LiveControl? = cells[id]

    fun replaceAll(newHome: Home, initial: Map<String, RawState>) {
        Snapshot.withMutableSnapshot {
            home = newHome
            raw.clear()
            raw.putAll(initial)
            val ids = initial.keys.mapTo(HashSet()) { ControlId(it) }
            cells.keys.retainAll(ids)
            for ((entityId, state) in initial) {
                val id = ControlId(entityId)
                val mapped = controlState(entityId, state)
                val cell = cells[id]
                if (cell == null) cells[id] = LiveControl(id, mapped) else cell.receive(mapped, state.contextId)
            }
        }
    }

    /** One subscribe_entities event, applied atomically. Returns the number of controls changed. */
    fun applyEvent(event: JsonObject): Int {
        var changed = 0
        Snapshot.withMutableSnapshot {
            event["a"]?.jsonObject?.forEach { (entityId, json) ->
                val state = parseCompressed(json.jsonObject)
                raw[entityId] = state
                val id = ControlId(entityId)
                val mapped = controlState(entityId, state)
                val cell = cells[id]
                if (cell == null) cells[id] = LiveControl(id, mapped) else cell.receive(mapped, state.contextId)
                changed++
            }
            event["c"]?.jsonObject?.forEach { (entityId, diff) ->
                val previous = raw[entityId] ?: return@forEach
                val state = previous.applyDiff(diff.jsonObject)
                raw[entityId] = state
                val mapped = controlState(entityId, state)
                val cell = cells[ControlId(entityId)] ?: return@forEach
                if (cell.state != mapped) changed++
                cell.receive(mapped, state.contextId)
            }
            event["r"]?.jsonArray?.forEach { element ->
                val entityId = element.jsonPrimitive.content
                raw.remove(entityId)
                cells.remove(ControlId(entityId))
                changed++
            }
        }
        return changed
    }

    fun lastKnownState(now: Long): LastKnownState {
        val snapshot = Snapshot.takeSnapshot()
        try {
            return snapshot.enter {
                LastKnownState(home, cells.mapValues { it.value.state }, now)
            }
        } finally {
            snapshot.dispose()
        }
    }
}
