package io.github.hazymorning.zuhause.feature.now

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.Person
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * What the card tells of, each topic for those the home's rules show it to ([NowRules]) and who keep it on for
 * themselves ([NowChoices]). [key] names it where the home keeps the rules and the choices; [isShownAtFirst] says
 * whether it shows to everyone before an administrator sets a rule: weak batteries only once one does.
 */
internal enum class NowTopic(val key: String, val isShownAtFirst: Boolean = true) {
    /** Rain, snow, a thunderstorm or hail within six hours, and frost within eighteen. */
    Weather("weather"),

    /** Smoke, water, gas and carbon monoxide detected. */
    Alarms("alarms"),

    /** Open windows and doors. */
    Openings("openings"),

    /** Updates of devices and of Home Assistant. */
    Updates("updates"),

    /** What Home Assistant itself has to say: its notifications, and the issues to repair. */
    System("system"),

    /** Batteries at 20 % or less that are not charging. */
    Batteries("batteries", isShownAtFirst = false),
}

/** Whom a topic shows to: the people of the home as Home Assistant knows them, by their person entity. */
@Serializable
internal sealed interface Audience {
    @Serializable
    @SerialName("everyone")
    data object Everyone : Audience

    @Serializable
    @SerialName("only")
    data class Only(val people: List<String>) : Audience

    @Serializable
    @SerialName("except")
    data class Except(val people: List<String>) : Audience

    @Serializable
    @SerialName("nobody")
    data object Nobody : Audience
}

/**
 * Whether the person [viewer] is among the audience: someone signed in as no person of the home is among everyone and
 * those not left out, never among those named.
 */
internal fun Audience.includes(viewer: ControlId?): Boolean =
    when (this) {
        Audience.Everyone -> true
        Audience.Nobody -> false
        is Audience.Only -> viewer != null && viewer.value in people
        is Audience.Except -> viewer == null || viewer.value !in people
    }

/**
 * The topics the person [viewer] sees: those the [rules] of the home show them and they keep on for themselves
 * ([choices]). The choices only take away.
 */
internal fun shownTopics(rules: NowRules, choices: NowChoices, viewer: ControlId?): Set<NowTopic> =
    NowTopic.entries.filterTo(mutableSetOf()) { rules.audienceOf(it).includes(viewer) && choices.isOn(it) }

/** The person the user signed in as [userId] is, by the user Home Assistant links them to; null where none is. */
internal fun List<Person>.viewer(userId: String?): ControlId? = userId?.let { id -> find { it.userId == id }?.id }

/**
 * Who sees which topic, as the home keeps it for everyone; only an administrator changes it. A topic without a rule
 * shows as it does at first ([NowTopic.isShownAtFirst]).
 */
internal data class NowRules(val audiences: Map<NowTopic, Audience> = emptyMap()) {
    fun audienceOf(topic: NowTopic): Audience =
        audiences[topic] ?: if (topic.isShownAtFirst) Audience.Everyone else Audience.Nobody

    fun with(topic: NowTopic, audience: Audience): NowRules = copy(audiences = audiences + (topic to audience))

    /** The rules as the home keeps them: each topic's audience under its key. */
    fun toJson(): JsonElement =
        JsonObject(
            audiences.entries.associate { (topic, audience) ->
                topic.key to keptJson.encodeToJsonElement(Audience.serializer(), audience)
            },
        )

    companion object {
        /** The rules the home keeps as [json]; a rule this version cannot read counts as none, the others still do. */
        fun of(json: JsonElement?): NowRules {
            val kept = json as? JsonObject ?: return NowRules()
            val audiences =
                NowTopic.entries.mapNotNull { topic ->
                    kept[topic.key]?.let { audience -> audienceOf(audience)?.let { topic to it } }
                }
            return NowRules(audiences.toMap())
        }

        private fun audienceOf(json: JsonElement): Audience? =
            try {
                keptJson.decodeFromJsonElement(Audience.serializer(), json)
            } catch (_: SerializationException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            }
    }
}

/**
 * The topics a user has turned off for themselves, as the home keeps it for them alone on every device they sign in
 * on. They see a topic only where the rules show it to them too.
 */
internal data class NowChoices(val off: Set<NowTopic> = emptySet()) {
    fun isOn(topic: NowTopic): Boolean = topic !in off

    fun with(topic: NowTopic, isOn: Boolean): NowChoices = copy(off = if (isOn) off - topic else off + topic)

    /** The choices as the home keeps them: false under the key of each topic turned off. */
    fun toJson(): JsonElement = JsonObject(off.associate { it.key to JsonPrimitive(false) })

    companion object {
        fun of(json: JsonElement?): NowChoices {
            val kept = json as? JsonObject ?: return NowChoices()
            val off = NowTopic.entries.filter { (kept[it.key] as? JsonPrimitive)?.booleanOrNull == false }
            return NowChoices(off.toSet())
        }
    }
}

/** The key the home keeps the rules for everyone and each user's choices under. */
internal const val NOW_KEY = "balm_now"

private val keptJson = Json { ignoreUnknownKeys = true }
