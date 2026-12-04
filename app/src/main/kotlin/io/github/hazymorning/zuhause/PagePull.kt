package io.github.hazymorning.zuhause

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import io.github.hazymorning.zuhause.design.control.Haptics
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * A page pulled past the top of its list or past its end, header and all, as a page that goes no further feels in
 * other apps: the finger moves the whole page ([offset]) against a resistance that grows with the pull, and the page
 * springs back when it lets go. Where the page loads afresh ([onRefresh]), a pull far enough down ticks, and its release
 * holds the page a little down, its mark turning ([isRefreshing]), until the page has loaded.
 */
@Stable
internal class PagePull(
    private val scope: CoroutineScope,
    private val haptics: Haptics,
    private val reach: Float,
    private val trigger: Float,
    private val hold: Float,
    private val onRefresh: () -> (suspend () -> Unit)?,
) : NestedScrollConnection {
    /** How far the page is pulled, in pixels: down while positive, up while negative. */
    var offset by mutableFloatStateOf(0f)
        private set

    /** True while the page loads afresh after a pull. */
    var isRefreshing by mutableStateOf(false)
        private set

    /** How far a pull down has gone to a refresh, from 0 to 1 where its release refreshes. */
    val progress: Float get() = if (onRefresh() == null) 0f else (offset / trigger).coerceIn(0f, 1f)

    private var settling: Job? = null

    // A move back while the page is pulled takes the pull in before the list scrolls.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val isBack = offset > 0f && available.y < 0f || offset < 0f && available.y > 0f
        if (source != NestedScrollSource.UserInput || !isBack) return Offset.Zero
        settling?.cancel()
        val next = if (offset > 0f) (offset + available.y).coerceAtLeast(0f) else (offset + available.y).coerceAtMost(0f)
        val taken = next - offset
        offset = next
        return Offset(x = 0f, y = taken)
    }

    // What the list leaves at its top or end pulls the page, the less the further it is pulled already.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        settling?.cancel()
        val before = offset
        val resistance = (1f - abs(offset) / reach).coerceAtLeast(LEAST_GIVE) * GIVE
        offset = (offset + available.y * resistance).coerceIn(-reach, reach)
        val canRefresh = onRefresh() != null && !isRefreshing
        if (canRefresh && before < trigger && offset >= trigger) haptics.tick()
        return Offset(x = 0f, y = available.y)
    }

    // The finger lets go: a pull past the mark refreshes, any other springs back; a pulled page takes no fling.
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (offset == 0f) return Velocity.Zero
        val refresh = onRefresh()
        if (refresh != null && offset >= trigger && !isRefreshing) {
            isRefreshing = true
            scope.launch {
                try {
                    coroutineScope {
                        launch { refresh() }
                        delay(LEAST_TURN_MILLIS)
                    }
                } finally {
                    isRefreshing = false
                    settle(to = 0f)
                }
            }
            settle(to = hold)
        } else {
            settle(to = if (isRefreshing && offset > 0f) hold else 0f)
        }
        return available
    }

    // Springs the page to [to] unless a new pull takes over.
    private fun settle(to: Float) {
        settling?.cancel()
        settling =
            scope.launch {
                animate(
                    initialValue = offset,
                    targetValue = to,
                    animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessLow),
                ) { value, _ -> offset = value }
            }
    }
}

/** A [PagePull] for a page, which loads afresh where [onRefresh] is given. */
@Composable
internal fun rememberPagePull(onRefresh: (suspend () -> Unit)?): PagePull {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val refresh by rememberUpdatedState(onRefresh)
    val density = LocalDensity.current
    return remember(scope, haptics, density) {
        with(density) {
            PagePull(
                scope = scope,
                haptics = haptics,
                reach = Sizes.pullReach.toPx(),
                trigger = Sizes.pullRefresh.toPx(),
                hold = Sizes.pullHold.toPx(),
                onRefresh = { refresh },
            )
        }
    }
}

// How much of the finger's way moves the page at first, and the least of it however far the page is pulled.
private const val GIVE = 0.5f
private const val LEAST_GIVE = 0.1f

// The mark turns at least this long, so that a refresh that is over at once still shows that it happened.
private const val LEAST_TURN_MILLIS = 700L
