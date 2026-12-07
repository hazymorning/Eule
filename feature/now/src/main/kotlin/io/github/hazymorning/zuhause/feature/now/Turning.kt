package io.github.hazymorning.zuhause.feature.now

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.now.NowTurn
import java.time.Duration
import java.time.Instant
import kotlin.time.toJavaDuration

/**
 * Which slide Home's head shows ([shown]) and how it came ([step], [isSideways]), as what is going on now changes
 * ([pick]) and as it turns, on its own or by hand ([turn]). It shows the first of what it turns through until it has
 * turned once, and again whenever an entry other than the one before comes first. What is news turns to it at once:
 * an entry that came within [Timing.nowNews] and was not there before. Changes come in bursts, as when the home is
 * read again, so the head changes on its own only after a slide has shown a moment ([Timing.nowShow]), and then to the
 * latest it picked; a slide that has gone gives way at once. One for the app for as long as it runs, so that Home
 * shows its head as it left it.
 */
@Stable
internal class Turning {
    /** The key of the slide shown; null until one is picked. */
    var shown: String? by mutableStateOf(null)
        private set

    /** How [shown] came: a step onward (1) or back (−1), after a swipe across the head ([isSideways]) or not. */
    var step: Int by mutableIntStateOf(1)
        private set

    var isSideways: Boolean by mutableStateOf(false)
        private set

    /** Whether Home has shown its head with more than one slide yet, whose first slide comes in that first time. */
    var isIntroduced: Boolean by mutableStateOf(false)

    private var turnable: List<String> = emptyList()
    private var target: String? = null
    private var top: String? = null
    private var isTurned = false
    private var shownAt: Instant = Instant.EPOCH
    private var isWaiting = false
    private var waiting = Way(step = 1, isSideways = false)

    // The keys of the entries there were the last time they were known; null until they first are, so that what is
    // there then is no news.
    private var seen: Set<String>? = null

    /**
     * Picks what the head shows out of [state] at [now]: the entry that is news, else the slide shown where it still
     * turns and the head has turned and no other entry came first, else the first. Says how long until the slide
     * picked shows ([Picked.wait]), where the one shown stays a moment first, and the entry that is news.
     */
    fun pick(state: NowState, now: Instant): Picked {
        val news =
            seen?.let { seen ->
                state.entries.firstOrNull { entry ->
                    val at = entry.at
                    entry.key !in seen && at != null && Duration.between(at, now).abs() < NEWS
                }
            }
        if (state.isKnown) seen = state.entries.mapTo(mutableSetOf()) { it.key }
        val keys = turnableKeys(state)
        turnable = keys
        val first = keys.firstOrNull()
        val hasTopMoved = first != null && state.entries.any { it.key == first } && first != top
        top = first
        val fresh = news?.key?.takeIf { it in keys }
        val picked =
            when {
                fresh != null -> fresh
                target !in keys || hasTopMoved || !isTurned -> first
                else -> target
            }
        return Picked(wait = show(picked, Way(step = 1, isSideways = false), now, isAtOnce = false), news = news)
    }

    /** Shows the slide picked last, once its time has come ([Picked.wait]); nothing where none waits any more. */
    fun showPicked(now: Instant) {
        if (isWaiting) show(target, waiting, now, isAtOnce = true)
    }

    /** Turns [by] a step onward (1) or back (−1), as the time of a slide ends or the user turns it ([how]). */
    fun turn(by: Int, how: NowTurn, now: Instant) {
        if (turnable.size < 2) return
        isTurned = true
        val index = turnable.indexOf(shown).coerceAtLeast(0)
        val next = turnable[(index + by).mod(turnable.size)]
        show(next, Way(step = by, isSideways = how == NowTurn.Swipe), now, isAtOnce = true)
    }

    // Shows [key], or says how long until it may: a slide shown stays a moment unless it has gone or this is at once.
    private fun show(key: String?, way: Way, now: Instant, isAtOnce: Boolean): Duration? {
        target = key
        isWaiting = false
        if (key == shown) return null
        val wait = Duration.between(now, shownAt.plus(SHOW))
        if (shown in turnable && !isAtOnce && !wait.isNegative && !wait.isZero) {
            isWaiting = true
            waiting = way
            return wait
        }
        shown = key
        shownAt = now
        step = way.step
        isSideways = way.isSideways
        return null
    }

    private class Way(val step: Int, val isSideways: Boolean)
}

/** What [Turning.pick] picked: how long until it shows, where it waits, and the entry that is news, if one is. */
internal class Picked(val wait: Duration?, val news: NowEntry?)

private val SHOW = Timing.nowShow.toJavaDuration()
private val NEWS = Timing.nowNews.toJavaDuration()
