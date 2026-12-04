package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.RoomId
import java.math.BigInteger
import java.text.Collator
import java.util.Locale

/**
 * S11, a room's groups: one unnamed group below the threshold, else one per topic, and in More first one per word
 * class that several shown cards share. Cards are ordered by type, group cards first, then by name.
 */
internal fun groupsOf(
    room: SetupRoom,
    cards: List<GeneratedCard>,
    input: SetupInput,
    collator: Collator,
): List<GeneratedGroup> {
    val isGrouped = cards.count { it.isVisible } >= input.groupingMinCards
    val words = if (room.id == RoomId.More && isGrouped) wordsOf(cards, input.roomWords) else emptyMap()
    val absorbed = cards.filter { it.unit.absorbedBy != null }.groupBy { it.unit.absorbedBy }
    val sorted = cards.filter { it.unit.absorbedBy == null }.sortedWith(cardOrder(room.words, collator))

    fun group(suffix: String, topic: GroupTopic?, name: String?, members: List<GeneratedCard>) =
        GeneratedGroup(
            id = GroupId("${room.id.value}/$suffix"),
            topic = topic,
            name = name,
            cards = members.flatMap { card -> listOf(card.key) + absorbed[card.key].orEmpty().map { it.key } },
        )
    val wordGroups =
        input.roomWords.filter { it in words.values }.map { word ->
            val members = sorted.filter { words[it.key] == word }
            group(suffix = "word/${word.classId}", topic = null, name = word.name, members = members)
        }
    val rest = sorted.filter { it.key !in words }
    val others =
        if (isGrouped) {
            GroupTopic.entries.map { topic ->
                val members = rest.filter { it.topic == topic }
                group(suffix = topic.name.lowercase(Locale.ROOT), topic = topic, name = null, members = members)
            }
        } else {
            listOf(group(suffix = "all", topic = null, name = null, members = rest))
        }
    return (wordGroups + others).filter { it.cards.isNotEmpty() }
}

// The word class of each card in More whose class at least two shown cards share, one of them controllable.
private fun wordsOf(cards: List<GeneratedCard>, classes: List<RoomWord>): Map<CardKey, RoomWord> {
    val classOf = cards.mapNotNull { card -> classes.firstClass(card.unit.names)?.let { card.key to it } }.toMap()
    val byClass = cards.filter { it.isVisible && it.key in classOf }.groupBy { classOf.getValue(it.key) }
    val shared =
        byClass.filterValues { members ->
            members.size >= PROPOSAL_MIN_CARDS && members.count { it.unit.isControllable } >= PROPOSAL_MIN_CONTROLLABLE
        }
    return classOf.filterValues { it in shared }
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

public val CardType.topic: GroupTopic
    get() =
        when (this) {
            CardType.Light -> GroupTopic.Light
            CardType.Scene -> GroupTopic.Scene
            CardType.Climate -> GroupTopic.Climate
            CardType.Cover -> GroupTopic.Cover
            CardType.Media -> GroupTopic.Media
            CardType.Switch, CardType.Vacuum, CardType.Generic, CardType.Sensor -> GroupTopic.Other
            CardType.Lock, CardType.Camera, CardType.Detector -> GroupTopic.Safety
        }
