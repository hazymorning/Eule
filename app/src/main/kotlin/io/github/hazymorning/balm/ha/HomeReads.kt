package io.github.hazymorning.balm.ha

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.add
import kotlinx.serialization.json.buildJsonObject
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

    /** The home's areas, each with its name and, where it has one, its picture. */
    suspend fun areas(connection: HaConnection): JsonElement? =
        connection.request(buildJsonObject { put("type", "config/area_registry/list") })

    /** The past of [ids] over the last [hours] up to [now]: for each, its states and when each came, oldest first. */
    suspend fun history(connection: HaConnection, ids: List<String>, hours: Int, now: Instant = Instant.now()): JsonElement? {
        val span = hours.coerceIn(1, MOST_HOURS).toLong()
        return connection.request(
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
    }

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
