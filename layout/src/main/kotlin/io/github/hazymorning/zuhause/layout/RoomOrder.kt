package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.Level
import io.github.hazymorning.zuhause.haclient.LevelId
import io.github.hazymorning.zuhause.haclient.RoomId

/**
 * The bucket a room on [level] is ordered in (S10): levels from the ground up (0, 1, 2, then -1, -2), then levels
 * without a number in the server's order, then rooms without a level.
 */
internal fun bucketOf(level: LevelId?, levels: List<Level>): Int {
    val numbered = levels.mapNotNull { it.number?.let { number -> it.id to number } }
    val upwards = numbered.filter { it.second >= 0 }.sortedBy { it.second }
    val downwards = numbered.filter { it.second < 0 }.sortedByDescending { it.second }
    val ordered = (upwards + downwards).map { it.first } + levels.filter { it.number == null }.map { it.id }
    return ordered.indexOf(level).takeIf { it >= 0 } ?: ordered.size
}

/**
 * These items in the order of [snapshot]; every other item goes right after its nearest predecessor here that is
 * already placed, or to the front.
 */
internal fun <T> List<T>.inOrderOf(snapshot: List<T>): List<T> {
    val result = snapshot.filterTo(mutableListOf()) { it in this }
    forEachIndexed { index, item ->
        if (item !in result) {
            val predecessor = take(index).lastOrNull { it in result }
            result.add(predecessor?.let { result.indexOf(it) + 1 } ?: 0, item)
        }
    }
    return result
}

/**
 * [order] with neighbours in one bucket swapped while the later one is used clearly more, in each bucket whose rooms
 * together hold [ROOM_ORDER_WARM_UP_USES] decayed uses.
 */
internal fun hysteresis(order: List<RoomId>, buckets: Map<RoomId, Int>, scores: Map<RoomId, Double>): List<RoomId> {
    val score = { room: RoomId -> scores[room] ?: 0.0 }
    val byBucket = order.groupBy { buckets[it] }
    val warm = byBucket.filterValues { rooms -> rooms.sumOf(score) >= ROOM_ORDER_WARM_UP_USES }.keys
    val result = order.toMutableList()
    var isSwapped = true
    while (isSwapped) {
        isSwapped = false
        for (index in 1 until result.size) {
            val (previous, next) = result[index - 1] to result[index]
            val isClearlyMore = score(next) > ROOM_ORDER_MARGIN_FACTOR * score(previous) + ROOM_ORDER_MARGIN_USES
            if (buckets[previous] == buckets[next] && buckets[next] in warm && isClearlyMore) {
                result[index - 1] = next
                result[index] = previous
                isSwapped = true
            }
        }
    }
    return result
}

private const val ROOM_ORDER_MARGIN_FACTOR = 1.25
private const val ROOM_ORDER_MARGIN_USES = 4
private const val ROOM_ORDER_WARM_UP_USES = 15
