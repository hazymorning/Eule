package io.github.hazymorning.malu.ha

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.time.Instant
import java.time.temporal.ChronoUnit

/**
 * What a page may read from Home Assistant beyond the states it follows, and the rooms for the example dashboard.
 * None of these change anything in the home.
 */
object HomeReads {
    /** The longest past a page may read at once, in hours, and how many entities at once. */
    private const val MOST_HOURS = 168
    private const val MOST_ENTITIES = 20

    /** The most states a page receives for one entity; a longer past comes thinned, so that a chart keeps its shape. */
    const val MOST_POINTS = 1500

    suspend fun areas(connection: HaConnection): JsonElement? =
        connection.request(buildJsonObject { put("type", "config/area_registry/list") })

    /** The home's areas and where its entities are, from its registries; none where one cannot be read. */
    suspend fun rooms(connection: HaConnection): Rooms = try {
        Rooms.of(
            areas(connection),
            connection.request(buildJsonObject { put("type", "config/device_registry/list") }),
            connection.request(buildJsonObject { put("type", "config/entity_registry/list_for_display") }),
        )
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Rooms.NONE
    }

    /** The past states of [ids] over the last [hours], oldest first and thinned by [thin]. */
    suspend fun history(connection: HaConnection, ids: List<String>, hours: Int): JsonElement? {
        val now = Instant.now()
        val span = hours.coerceIn(1, MOST_HOURS).toLong()
        val answer = connection.request(
            buildJsonObject {
                put("type", "history/history_during_period")
                put("start_time", now.minus(span, ChronoUnit.HOURS).toString())
                put("end_time", now.toString())
                putJsonArray("entity_ids") { ids.take(MOST_ENTITIES).forEach { add(it) } }
                put("include_start_time_state", true)
                put("significant_changes_only", false)
                put("minimal_response", true)
                put("no_attributes", true)
            },
        )
        return withContext(Dispatchers.Default) { thin(answer) }
    }

    /**
     * Cuts each entity's states down to [MOST_POINTS], keeping the first and the last. Words such as on and off keep
     * every change that fits, else the first and last change of each stretch of time; numbers keep each stretch's
     * lowest and highest value, and the edges of gaps as for words.
     */
    fun thin(answer: JsonElement?): JsonElement? {
        val past = answer as? JsonObject ?: return answer
        return JsonObject(
            past.mapValues { (_, states) -> if (states is JsonArray && states.size > MOST_POINTS) thinned(states) else states },
        )
    }

    private fun thinned(states: JsonArray): JsonArray {
        val last = states.lastIndex
        val words = states.map(::word)
        val values = words.map { it?.toDoubleOrNull()?.takeIf(Double::isFinite) }
        // Numbers if at least half the states are; unavailable and unknown are gaps and do not count.
        val said = words.count { it != "unavailable" && it != "unknown" }
        val numbers = values.count { it != null }.let { it > 0 && it * 2 >= said }
        // Marks: where words change, or where a gap in numbers starts and ends.
        val marked = BooleanArray(states.size) { i ->
            i in 1 until last && if (numbers) (values[i] == null) != (values[i - 1] == null) else words[i] != words[i - 1]
        }
        val marks = marked.count { it }
        // Each stretch has room for two states, which numbers fill with their low and high. Numbers keep every mark
        // only where that leaves at least as many stretches as keeping just the first and last mark of each.
        val room = MOST_POINTS - 2
        val everyMark = marks <= if (numbers) room - 2 * (room / 4) else room
        val stretches = when {
            !numbers -> room / 2
            everyMark -> (room - marks) / 2
            else -> room / 4
        }
        // Stretches span equal time where every state has a timestamp, else equal numbers of states.
        val times = states.map(::time).takeIf { list -> list.all { it != null } }?.map { it!! }
        val start = times?.first() ?: 0.0
        val length = times?.let { it.last() - start }?.takeIf { it > 0 }
        val stretchOf = { i: Int ->
            val share = if (times != null && length != null) (times[i] - start) / length else i.toDouble() / last
            (share * stretches).toInt().coerceIn(0, stretches - 1)
        }
        val keep = BooleanArray(states.size)
        keep[0] = true
        keep[last] = true
        // Keeps per stretch the state that [better] prefers among those that [counts].
        fun keepBest(counts: (Int) -> Boolean, better: (Int, Int) -> Boolean) {
            val best = IntArray(stretches) { -1 }
            for (i in 1 until last) {
                if (!counts(i)) continue
                val stretch = stretchOf(i)
                if (best[stretch] < 0 || better(i, best[stretch])) best[stretch] = i
            }
            best.forEach { if (it >= 0) keep[it] = true }
        }
        if (everyMark) {
            for (i in 1 until last) if (marked[i]) keep[i] = true
        } else {
            keepBest({ marked[it] }) { _, _ -> false }
            keepBest({ marked[it] }) { _, _ -> true }
        }
        if (numbers) {
            keepBest({ values[it] != null }) { i, best -> values[i]!! < values[best]!! }
            keepBest({ values[it] != null }) { i, best -> values[i]!! > values[best]!! }
        }
        return JsonArray(states.filterIndexed { i, _ -> keep[i] })
    }

    private fun word(item: JsonElement): String? = ((item as? JsonObject)?.let { it["s"] ?: it["state"] } as? JsonPrimitive)?.contentOrNull

    private fun time(item: JsonElement): Double? = ((item as? JsonObject)?.let { it["lu"] ?: it["lc"] } as? JsonPrimitive)?.doubleOrNull

    /**
     * The settings for each entity that a scene made in Home Assistant's editor keeps, by its [configId]; null where
     * Home Assistant has none to give, as for a scene written in YAML.
     */
    suspend fun scene(http: OkHttpClient, base: HttpUrl, token: String, configId: String): JsonObject? {
        val url = base.newBuilder().addPathSegments("api/config/scene/config").addPathSegment(configId).build()
        val request = Request.Builder().url(url).header("Authorization", "Bearer $token").build()
        http.newCall(request).await().use { response ->
            if (response.code == 401) throw AuthRejectedException("scene")
            if (response.code == 404) return null
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val config = HaJson.parseToJsonElement(response.body.string()) as? JsonObject ?: return null
            return config["entities"] as? JsonObject
        }
    }
}
