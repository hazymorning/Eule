package io.github.hazymorning.zuhause.layout

import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.RoomId
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.concurrent.TimeUnit
import kotlin.math.pow

/**
 * Use, counted per day, with what the last re-rank fixed: the day it ran, the counts and total then, the room order and
 * the cards unavailable then. Generation reads only what the re-rank fixed, so a use moves nothing until the next one.
 * [prior] is the server's prediction, asked for once and then kept; [totalUses] is never decayed and fades it.
 */
@Serializable
public data class UseRecord(
    public val version: Int = 1,
    public val counts: List<UseCount> = emptyList(),
    public val totalUses: Int = 0,
    public val prior: List<ControlId> = emptyList(),
    public val isPriorFetched: Boolean = false,
    public val rankedCounts: List<UseCount> = emptyList(),
    public val rankedUses: Int = 0,
    public val roomOrder: List<RoomId> = emptyList(),
    public val unavailable: List<CardKey> = emptyList(),
    public val rankedOn: Long? = null,
)

/** One use of each of [subjects]: a card and the room it is shown in, or a room alone. */
public fun UseRecord.counted(subjects: Collection<LayoutKey>, now: Instant): UseRecord {
    val today = now.day
    val recent = counts.filter { today - it.day < USE_HISTORY_DAYS }
    val (current, earlier) = recent.partition { it.day == today && it.subject in subjects }
    val before = current.associate { it.subject to it.count }
    val added = subjects.map { subject -> UseCount(subject = subject, day = today, count = (before[subject] ?: 0) + 1) }
    return copy(counts = earlier + added, totalUses = totalUses + 1)
}

/**
 * The re-rank moment, a cold start or a return after [RERANK_BACKGROUND_MINUTES]: use decays to [now], the room order
 * follows use with hysteresis, and the cards whose main control is in [unavailable] stay out of the favourites until
 * the next re-rank, unless pinned.
 */
public fun UseRecord.rerank(generated: GeneratedLayout, unavailable: Set<ControlId>, now: Instant): UseRecord {
    val today = now.day
    val recent = counts.filter { today - it.day < USE_HISTORY_DAYS }
    val ranked = copy(counts = recent, rankedCounts = recent, rankedUses = totalUses, rankedOn = today)
    val scores = ranked.scores()
    val rooms = generated.rooms.filter { it.id != RoomId.More }
    val roomScores =
        rooms.associate { room ->
            val cards = generated.cards.values.filter { it.room == room.id && it.isVisible }
            room.id to (scores[LayoutKey.Room(room.id)] ?: 0.0) + cards.sumOf { scores[LayoutKey.Card(it.key)] ?: 0.0 }
        }
    return ranked.copy(
        roomOrder = hysteresis(rooms.map { it.id }, rooms.associate { it.id to it.bucket }, roomScores),
        unavailable =
        generated.cards.values
            .filter { it.unit.main.id in unavailable }
            .map { it.key },
    )
}

/** Each subject's decayed use as of the last re-rank; none before the first. */
internal fun UseRecord.scores(): Map<LayoutKey, Double> {
    val rankDay = rankedOn ?: return emptyMap()
    return rankedCounts
        .groupBy { it.subject }
        .mapValues { (_, counts) -> counts.sumOf { it.count * HALF.pow((rankDay - it.day) / USE_HALF_LIFE_DAYS) } }
}

/** The prior's weight for each control in it, by its first place, fading with local use as of the last re-rank. */
internal fun UseRecord.priorWeights(): Map<ControlId, Double> {
    val fade = (1 - rankedUses / PRIOR_FADE_USES).coerceAtLeast(0.0)
    return prior
        .withIndex()
        .distinctBy { it.value }
        .associate { (rank, control) -> control to PRIOR_WEIGHT * (1 - rank / (prior.size + 1.0)) * fade }
}

/** A return from the background re-ranks only after this long. */
public const val RERANK_BACKGROUND_MINUTES: Int = 30

private val Instant.day: Long get() = TimeUnit.SECONDS.toDays(epochSecond)

private const val HALF = 0.5
private const val USE_HALF_LIFE_DAYS = 14.0
private const val USE_HISTORY_DAYS = 60
private const val PRIOR_WEIGHT = 2.0
private const val PRIOR_FADE_USES = 30.0
