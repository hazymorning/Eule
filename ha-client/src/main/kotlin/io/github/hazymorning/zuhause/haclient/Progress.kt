package io.github.hazymorning.zuhause.haclient

/**
 * How far playback has come at [time], in epoch milliseconds: seconds from the start of what plays. While the player
 * plays, the reported position moves on by the time since it was reported, never past the end. The phone's clock can
 * run a little behind the server's, so that time counts from zero. Null unless the player reports a position and when
 * it stood there.
 */
public fun ControlState.Media.elapsedAt(time: Long): Double? {
    val start = position
    val since = positionAt?.let { (time - it).coerceAtLeast(0) }
    if (start == null || since == null) return null
    val elapsed = if (phase == MediaPhase.Playing) start + since / MILLIS_PER_SECOND else start
    return duration?.let { elapsed.coerceAtMost(it) } ?: elapsed
}

/** This state as of [time]: its position moved on to then, as if the player had reported it at that moment. */
internal fun ControlState.Media.asOf(time: Long): ControlState.Media =
    elapsedAt(time)?.let { copy(position = it, positionAt = time) } ?: this

private const val MILLIS_PER_SECOND = 1000.0
