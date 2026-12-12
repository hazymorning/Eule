package io.github.hazymorning.balm.ha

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
 * What a page may read from Home Assistant beyond the states it follows: the home's areas, the past of a few
 * entities and a scene's own settings. Each only reads; none of them changes anything in the home.
 */
object HomeReads {
    /** The longest past a page may read at once, in hours, and how many entities at once. */
    const val MOST_HOURS = 168
    const val MOST_ENTITIES = 20

    /** The most states a page receives for one entity; a longer past comes thinned, so that a chart keeps its shape. */
    const val MOST_POINTS = 1500

    /** The home's areas, each with its name and, where it has one, its picture. */
    suspend fun areas(connection: HaConnection): JsonElement? =
        connection.request(buildJsonObject { put("type", "config/area_registry/list") })

    /**
     * The past of [ids] over the last [hours] up to [now]: for each, its states and when each came, oldest first, at most
     * [MOST_POINTS] of them ([thin]).
     */
    suspend fun history(connection: HaConnection, ids: List<String>, hours: Int, now: Instant = Instant.now()): JsonElement? {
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
     * Each entity's states in a past as Home Assistant gives it, at most [most] of them, in their order; the first and
     * the last state always stay. Of words, such as on and off, every change stays as long as they fit, else the first
     * and the last change within each short stretch of time. Of numbers, each stretch keeps its lowest and its highest
     * value, and the edges of a gap stay as long as they fit, else the first and the last edge within each stretch.
     */
    fun thin(answer: JsonElement?, most: Int = MOST_POINTS): JsonElement? {
        require(most >= 6) { "A past cannot be thinned to fewer than 6 states" }
        val past = answer as? JsonObject ?: return answer
        return JsonObject(past.mapValues { (_, states) -> if (states is JsonArray && states.size > most) thinned(states, most) else states })
    }

    private fun thinned(states: JsonArray, most: Int): JsonArray {
        val last = states.lastIndex
        val words = states.map(::word)
        val values = words.map { it?.toDoubleOrNull()?.takeIf(Double::isFinite) }
        // A past of numbers is one where at least half of what the entity said was a number; the words Home Assistant
        // gives while it knows nothing are gaps and do not count against them.
        val said = words.count { it != "unavailable" && it != "unknown" }
        val numbers = values.count { it != null }.let { it > 0 && it * 2 >= said }
        // What has to show: of words, where they change; of numbers, where a gap starts and where it ends.
        val marked = BooleanArray(states.size) { i ->
            i in 1 until last && if (numbers) (values[i] == null) != (values[i - 1] == null) else words[i] != words[i - 1]
        }
        val marks = marked.count { it }
        // Besides the first and the last state, each stretch of time has room for two states: numbers fill it with
        // their low and high, and marks that fit stay all. Where keeping every mark would leave fewer stretches than
        // keeping only the first and the last mark of each, numbers keep only those.
        val room = most - 2
        val everyMark = marks <= if (numbers) room - 2 * (room / 4) else room
        val stretches = when {
            !numbers -> room / 2
            everyMark -> (room - marks) / 2
            else -> room / 4
        }
        // Where every state says when it came, the stretches are of equal time; otherwise of equal count.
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
        // Of each stretch, the state that best fits [better] among those [counts].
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
     * The settings that a scene made in Home Assistant's editor keeps for each of its entities, found by the scene's
     * own [configId]; null where Home Assistant keeps none it can give, as for a scene written in YAML.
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
