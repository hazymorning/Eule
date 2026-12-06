package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import java.math.BigInteger
import java.text.Collator
import java.util.Locale

/**
 * S11, a room's groups, the sections of its page: one per topic that holds a card, in the topics' order, so that a
 * room's page is laid out by the kind of its devices until the user arranges it otherwise. Cards are ordered by type,
 * group cards first, then by name.
 */
internal fun groupsOf(room: SetupRoom, cards: List<GeneratedCard>, collator: Collator): List<GeneratedGroup> {
    val absorbed = cards.filter { it.unit.absorbedBy != null }.groupBy { it.unit.absorbedBy }
    val sorted = cards.filter { it.unit.absorbedBy == null }.sortedWith(cardOrder(room.words, collator))
    return GroupTopic.entries
        .map { topic ->
            GeneratedGroup(
                id = GroupId("${room.id.value}/${topic.name.lowercase(Locale.ROOT)}"),
                topic = topic,
                name = null,
                cards =
                sorted
                    .filter { it.topic == topic }
                    .flatMap { card -> listOf(card.key) + absorbed[card.key].orEmpty().map { it.key } },
            )
        }.filter { it.cards.isNotEmpty() }
}

private fun cardOrder(words: WordSet, collator: Collator): Comparator<GeneratedCard> {
    val names = naturalOrder(collator)
    val byType = compareBy<GeneratedCard> { typeOrder.indexOf(it.unit.main.cardType) }
    val byName = compareBy<GeneratedCard, String>(names) { it.nameIn(words).orEmpty() }
    val groupCardsFirst = byType.thenBy { !it.isGroupCard }
    return groupCardsFirst.then(byName).thenBy { it.key.text }
}

// A scene's members only place it, so only a light, switch or cover card with members counts as a group card.
private val GeneratedCard.isGroupCard: Boolean
    get() = includedControls.isNotEmpty() && unit.main.cardType in groupTypes

// Names compared by the collator, with digit runs compared as numbers ("Spot 2" before "Spot 10").
private fun naturalOrder(collator: Collator): Comparator<String> =
    Comparator { a, b ->
        val left = runs.findAll(a).map { it.value }.toList()
        val right = runs.findAll(b).map { it.value }.toList()
        val difference = left.zip(right).map { (x, y) -> compareRuns(x, y, collator) }.firstOrNull { it != 0 }
        difference ?: left.size.compareTo(right.size)
    }

private fun compareRuns(x: String, y: String, collator: Collator): Int {
    val isNumber = x.first().isDigit() && y.first().isDigit()
    return if (isNumber) BigInteger(x).compareTo(BigInteger(y)) else collator.compare(x, y)
}

private val runs = Regex("\\d+|\\D+")

internal val CardKey.text: String
    get() =
        when (this) {
            is CardKey.OfDevice -> "device:${device.value}"
            is CardKey.OfControl -> "control:${control.value}"
        }

// Card types in the order of their topics: the order cards are sorted in within a group.
private val typeOrder =
    listOf(
        CardType.Light,
        CardType.Scene,
        CardType.Climate,
        CardType.Cover,
        CardType.Media,
        CardType.Switch,
        CardType.Vacuum,
        CardType.Generic,
        CardType.Sensor,
        CardType.Lock,
        CardType.Camera,
        CardType.Detector,
    )

/** The section of a room's page that a card of this type stands in until the user puts it elsewhere. */
public val CardType.topic: GroupTopic
    get() =
        when (this) {
            CardType.Light -> GroupTopic.Light
            CardType.Scene -> GroupTopic.Scene
            CardType.Climate, CardType.Cover -> GroupTopic.Climate
            CardType.Media -> GroupTopic.Media
            CardType.Switch, CardType.Vacuum, CardType.Generic -> GroupTopic.Other
            CardType.Lock, CardType.Camera, CardType.Detector, CardType.Sensor -> GroupTopic.Safety
        }
