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
     * Each entity's states in a past as Home Assistant gives it, at most [most] of them. Of words, such as on and off,
     * every change stays and only repeats go; of numbers, each stretch of time keeps its lowest and its highest value.
     * The first and the last state always stay, and so do the edges of a gap in the numbers.
     */
    fun thin(answer: JsonElement?, most: Int = MOST_POINTS): JsonElement? {
        val past = answer as? JsonObject ?: return answer
        return JsonObject(past.mapValues { (_, states) -> if (states is JsonArray && states.size > most) thinned(states, most) else states })
    }

    private fun thinned(states: JsonArray, most: Int): JsonArray {
        val last = states.lastIndex
        val values = states.map { word(it)?.toDoubleOrNull()?.takeIf(Double::isFinite) }
        if (values.count { it != null } * 2 < states.size) {
            return JsonArray(states.filterIndexed { i, item -> i == 0 || i == last || word(item) != word(states[i - 1]) })
        }
        // Where every state says when it came, the stretches are of equal time; otherwise of equal count.
        val times = states.map(::time).takeIf { list -> list.all { it != null } }?.map { it!! }
        val start = times?.first() ?: 0.0
        val length = times?.let { it.last() - start }?.takeIf { it > 0 }
        val stretches = ((most - 2) / 2).coerceAtLeast(1)
        val stretchOf = { i: Int ->
            val share = if (times != null && length != null) (times[i] - start) / length else i.toDouble() / last
            (share * stretches).toInt().coerceIn(0, stretches - 1)
        }
        val keep = BooleanArray(states.size)
        keep[0] = true
        keep[last] = true
        val low = IntArray(stretches) { -1 }
        val high = IntArray(stretches) { -1 }
        for (i in 1 until last) {
            val value = values[i]
            // The edges of a gap in the numbers stay, so that it shows where it starts and where it ends.
            if ((value == null) != (values[i - 1] == null)) keep[i] = true
            if (value == null) continue
            val stretch = stretchOf(i)
            if (low[stretch] < 0 || value < values[low[stretch]]!!) low[stretch] = i
            if (high[stretch] < 0 || value > values[high[stretch]]!!) high[stretch] = i
        }
        for (stretch in 0 until stretches) {
            if (low[stretch] >= 0) keep[low[stretch]] = true
            if (high[stretch] >= 0) keep[high[stretch]] = true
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
