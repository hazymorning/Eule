package io.github.hazymorning.zuhause.feature.now

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull

/**
 * What the card tells of, each topic for those who keep it on for themselves ([NowChoices]). [key] names it where the
 * home keeps the choices; [isShownAtFirst] says whether it shows before the user chooses: weak batteries only once they
 * turn them on.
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

/** The topics the user sees: those they keep on for themselves ([choices]). */
internal fun shownTopics(choices: NowChoices): Set<NowTopic> = NowTopic.entries.filterTo(mutableSetOf(), choices::isOn)

/**
 * The topics a user has turned on or off for themselves, as the home keeps it for them alone on every device they sign
 * in on; a topic they have not chosen for shows as it does at first ([NowTopic.isShownAtFirst]).
 */
internal data class NowChoices(val chosen: Map<NowTopic, Boolean> = emptyMap()) {
    fun isOn(topic: NowTopic): Boolean = chosen[topic] ?: topic.isShownAtFirst

    fun with(topic: NowTopic, isOn: Boolean): NowChoices = copy(chosen = chosen + (topic to isOn))

    /** The choices as the home keeps them: under the key of each topic chosen for, whether it is on. */
    fun toJson(): JsonElement =
        JsonObject(chosen.entries.associate { (topic, isOn) -> topic.key to JsonPrimitive(isOn) })

    companion object {
        /** The choices the home keeps as [json]; a choice this version cannot read counts as none. */
        fun of(json: JsonElement?): NowChoices {
            val kept = json as? JsonObject ?: return NowChoices()
            val chosen =
                NowTopic.entries.mapNotNull { topic ->
                    (kept[topic.key] as? JsonPrimitive)?.booleanOrNull?.let { topic to it }
                }
            return NowChoices(chosen.toMap())
        }
    }
}

/** The key the home keeps each user's choices under. */
internal const val NOW_KEY = "balm_now"
