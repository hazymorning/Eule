package io.github.hazymorning.zuhause.haclient

/**
 * Someone of the home as Home Assistant knows them, a `person`: [userId] is the user they sign in as, null where they
 * sign in as none; [picture] is the server's path of their picture, where they have one.
 */
public data class Person(
    public val id: ControlId,
    public val name: String,
    public val userId: String?,
    public val picture: String?,
)

/** The people of the home, in the server's order. */
internal fun Source.people(): List<Person> =
    states.values
        .filter { it.entityId.substringBefore('.') == "person" }
        .map { state ->
            Person(
                id = ControlId(state.entityId),
                name = state.attributes.string("friendly_name") ?: state.entityId.substringAfter('.'),
                userId = state.attributes.string("user_id"),
                picture = state.attributes.string("entity_picture"),
            )
        }
