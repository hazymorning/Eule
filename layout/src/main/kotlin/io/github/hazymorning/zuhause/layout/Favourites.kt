package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * The favourites before the user's order applies (§8.6): [pinned] cards, then cards ranked by use and the prior, then
 * the most plausible cards in the slots left, spread over rooms and types where the cards allow. [rooms] are the shown
 * rooms in order, [cards] the shown cards in room and card order; those unavailable at the last re-rank are left out.
 * [controlsOf] gives every control a card stands for, a group's members included. Every card takes one of the
 * [slots], as many as the favourites show in their form.
 */
internal fun favourites(
    rooms: List<RoomId>,
    cards: List<CardLayout>,
    pinned: List<CardLayout>,
    input: SetupInput,
    slots: Int,
    controlsOf: (CardLayout) -> Collection<ControlId>,
): List<CardLayout> {
    val scores = input.use.scores()
    val prior = input.use.priorWeights()
    val eligible = cards.filter { it.key !in input.use.unavailable && it !in pinned }
    val controls = eligible.associateWith(controlsOf)
    val ranks =
        controls.mapValues { (card, controls) ->
            val priorWeight = controls.maxOfOrNull { prior[it] ?: 0.0 } ?: 0.0
            (scores[LayoutKey.Card(card.key)] ?: 0.0) + priorWeight
        }
    val count = slots.coerceAtLeast(pinned.size)
    val ranked = eligible.filter { ranks.getValue(it) > 0 }.sortedByDescending(ranks::getValue)
    val plausible =
        eligible.sortedByDescending { card ->
            card.plausibility(rooms, hasIncludes = controls.getValue(card).size > card.controls.size)
        }
    val unranked = plausible - ranked.toSet()
    val sameRoom = { chosen: List<CardLayout>, card: CardLayout -> chosen.count { it.room == card.room } }
    val sameType = { chosen: List<CardLayout>, card: CardLayout -> chosen.count { it.cardType == card.cardType } }
    // The caps spread the favourites over rooms and types. Where they leave slots empty, the type cap alone and then
    // plausibility alone fill them.
    val first = pinned + ranked.take(count - pinned.size)
    val underCaps = { chosen: List<CardLayout>, card: CardLayout ->
        sameRoom(chosen, card) < FAVOURITE_ROOM_CAP && sameType(chosen, card) < FAVOURITE_TYPE_CAP
    }
    val capped = first.filledWith(unranked, count, underCaps)
    val typeCapped = capped.filledWith(unranked, count) { chosen, card -> sameType(chosen, card) < FAVOURITE_TYPE_CAP }
    return typeCapped.filledWith(unranked, count) { _, _ -> true }
}

// These cards and, in order, as many of [cards] as fit while fewer than [count] are chosen.
private fun List<CardLayout>.filledWith(
    cards: List<CardLayout>,
    count: Int,
    fits: (chosen: List<CardLayout>, card: CardLayout) -> Boolean,
): List<CardLayout> =
    (cards - toSet()).fold(this) { chosen, card ->
        if (chosen.size < count && fits(chosen, card)) chosen + card else chosen
    }

// The type's weight times the room's: earlier rooms weigh more, More half, and a scene in More stands for the home.
private fun CardLayout.plausibility(rooms: List<RoomId>, hasIncludes: Boolean): Double {
    val isMore = room == RoomId.More
    if (cardType == CardType.Scene && isMore) return HOME_WIDE_SCENE
    val bonus = if (cardType == CardType.Light && hasIncludes) GROUP_LIGHT_BONUS else 0.0
    val typeWeight = (typeWeights[cardType] ?: 0.0) + bonus
    val position = rooms.indexOf(room).coerceAtLeast(0)
    val roomWeight = (if (isMore) MORE_FACTOR else 1.0) / (1 + ROOM_POSITION_STEP * position)
    return typeWeight * roomWeight
}

private val typeWeights =
    mapOf(
        CardType.Light to 0.8,
        CardType.Scene to 0.75,
        CardType.Lock to 0.7,
        CardType.Cover to 0.6,
        CardType.Media to 0.6,
        CardType.Climate to 0.55,
        CardType.Switch to 0.5,
        CardType.Camera to 0.45,
        CardType.Vacuum to 0.3,
        CardType.Generic to 0.3,
        CardType.Sensor to 0.15,
        CardType.Detector to 0.1,
    )

private const val HOME_WIDE_SCENE = 1.0
private const val GROUP_LIGHT_BONUS = 0.1
private const val ROOM_POSITION_STEP = 0.15
private const val MORE_FACTOR = 0.5
private const val FAVOURITE_ROOM_CAP = 2
private const val FAVOURITE_TYPE_CAP = 2
