package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** One stored user edit, one subtype per edit verb. */
@Serializable
public sealed interface LayoutChange {
    /**
     * [into] as the user left it: [order] holds every item, [moved] the items the user has ever dragged there, and
     * [placed] the items generated in another container, each with the room of that container at the drop.
     */
    @Serializable
    @SerialName("move")
    public data class Move(
        public val into: Container,
        public val order: List<LayoutKey>,
        public val moved: List<LayoutKey>,
        public val placed: Map<LayoutKey, RoomId>,
    ) : LayoutChange

    /**
     * [card] in [size] on one page: the page of its room where [view] is null, or Home where it is
     * [Container.HomeSections]. Each page keeps its own.
     */
    @Serializable
    @SerialName("resize")
    public data class Resize(public val card: CardKey, public val size: CardSize, public val view: Container? = null) :
        LayoutChange

    @Serializable
    @SerialName("hide")
    public data class Hide(public val subject: LayoutKey, public val fromFavouritesOnly: Boolean = false) : LayoutChange

    @Serializable
    @SerialName("show")
    public data class Show(public val subject: LayoutKey) : LayoutChange

    /**
     * [subject] left out of [view] alone, while it shows everywhere else as before: out of a tab's own list, a card or
     * a section off the page of its room, a room off Home, or a section of Home off it. Out of a section of the user's
     * own, which holds only what was put in it, the card is simply not put there.
     */
    @Serializable
    @SerialName("hide_in")
    public data class HideIn(public val subject: LayoutKey, public val view: Container) : LayoutChange

    /** [subject] back in [view]; for a section of the user's own on Home, put in it. */
    @Serializable
    @SerialName("show_in")
    public data class ShowIn(public val subject: LayoutKey, public val view: Container) : LayoutChange

    @Serializable
    @SerialName("rename")
    public data class Rename(public val subject: LayoutKey, public val name: String) : LayoutChange

    /** [icon] names the glyph the card wears in place of its own; blank brings its own back. */
    @Serializable
    @SerialName("set_icon")
    public data class SetIcon(public val card: CardKey, public val icon: String) : LayoutChange

    /** [image] names a file in the app's storage. */
    @Serializable
    @SerialName("set_image")
    public data class SetImage(public val card: CardKey, public val image: String) : LayoutChange

    /** A card of its own for [control], at the end of [into]: a group, or the favourites as a pinned card. */
    @Serializable
    @SerialName("add_card")
    public data class AddCard(public val control: ControlId, public val into: Container) : LayoutChange

    @Serializable
    @SerialName("create_room")
    public data class CreateRoom(public val room: RoomId, public val name: String, public val words: List<String>) :
        LayoutChange

    /**
     * A section of [room]'s page of the user's own, after the others; [topic], where given, is the kind of card it is
     * made for, which names it while [name] is blank.
     */
    @Serializable
    @SerialName("create_group")
    public data class CreateGroup(
        public val group: GroupId,
        public val room: RoomId,
        public val name: String,
        public val topic: GroupTopic? = null,
    ) : LayoutChange

    /** A section of the user's own on Home, named [name], after Home's other sections. */
    @Serializable
    @SerialName("create_section")
    public data class CreateSection(public val section: GroupId, public val name: String) : LayoutChange

    @Serializable
    @SerialName("pin")
    public data class Pin(public val card: CardKey) : LayoutChange

    @Serializable
    @SerialName("unpin")
    public data class Unpin(public val card: CardKey) : LayoutChange

    /** [room] null is Home; [image] names a file in the app's storage. */
    @Serializable
    @SerialName("set_backdrop")
    public data class SetBackdrop(public val room: RoomId?, public val image: String) : LayoutChange

    /** [accent] is the key of the design system's accent: Neutral, or a colour as a hex code, such as `#3A7D5C`. */
    @Serializable
    @SerialName("set_accent")
    public data class SetAccent(public val accent: String) : LayoutChange

    /**
     * The favourites are the user's own: the cards pinned, in their order, and no others. Use brings no card in, and
     * none takes the place of one taken out. The user's first change of the favourites writes it, after a pin for each
     * favourite shown then, so that nothing changes but what the user changed.
     */
    @Serializable
    @SerialName("keep_favourites")
    public data object KeepFavourites : LayoutChange

    /** [section] in [form]: a grid, or a row that scrolls sideways. */
    @Serializable
    @SerialName("set_form")
    public data class SetForm(public val section: Section, public val form: SectionForm) : LayoutChange

    /** [bundle]'s players as one, in place of the bundle its main player was in before, if any. */
    @Serializable
    @SerialName("bundle")
    public data class Bundle(public val bundle: PlayerBundle) : LayoutChange

    /** The players of [main]'s bundle each on its own again. */
    @Serializable
    @SerialName("unbundle")
    public data class Unbundle(public val main: ControlId) : LayoutChange
}

/**
 * The bundles of players these changes make, the latest of each main player, in the order they were made; a player in
 * more than one of them is in the newest only.
 */
public fun List<LayoutChange>.bundles(): List<PlayerBundle> {
    val latest = LinkedHashMap<ControlId, PlayerBundle>()
    for (change in this) {
        val main =
            when (change) {
                is LayoutChange.Bundle -> change.bundle.main
                is LayoutChange.Unbundle -> change.main
                else -> continue
            }
        latest.remove(main)
        if (change is LayoutChange.Bundle) latest[main] = change.bundle
    }
    val claimed = mutableSetOf<ControlId>()
    val kept =
        latest.values.reversed().mapNotNull { bundle ->
            val members = bundle.members.filter { it !in claimed }
            if (bundle.main !in members || members.size < 2) return@mapNotNull null
            claimed += members
            bundle.copy(members = members)
        }
    return kept.reversed()
}

/** What a change sets something of; a move sets the order of its container only. */
internal val LayoutChange.subjects: Set<LayoutKey>
    get() =
        when (this) {
            is LayoutChange.Resize -> setOf(LayoutKey.Card(card))
            is LayoutChange.SetIcon -> setOf(LayoutKey.Card(card))
            is LayoutChange.SetImage -> setOf(LayoutKey.Card(card))
            is LayoutChange.Pin -> setOf(LayoutKey.Card(card))
            is LayoutChange.Unpin -> setOf(LayoutKey.Card(card))
            is LayoutChange.Hide -> setOf(subject)
            is LayoutChange.Show -> setOf(subject)
            is LayoutChange.HideIn -> setOf(subject)
            is LayoutChange.ShowIn -> setOf(subject)
            is LayoutChange.Rename -> setOf(subject)
            is LayoutChange.AddCard -> setOf(LayoutKey.Card(CardKey.OfControl(control)))
            is LayoutChange.CreateRoom -> setOf(LayoutKey.Room(room))
            is LayoutChange.CreateGroup -> setOf(LayoutKey.Group(group), LayoutKey.Room(room))
            is LayoutChange.CreateSection -> setOf(LayoutKey.Block(Section.Own(section)))
            is LayoutChange.SetBackdrop -> setOfNotNull(room?.let(LayoutKey::Room))
            is LayoutChange.SetForm -> setOf(section.subject)
            is LayoutChange.Bundle -> setOf(LayoutKey.Player(bundle.main))
            is LayoutChange.Unbundle -> setOf(LayoutKey.Player(main))
            is LayoutChange.Move, is LayoutChange.SetAccent, LayoutChange.KeepFavourites -> emptySet()
        }
