package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animate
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
import io.github.hazymorning.zuhause.design.sheet.PullClose
import io.github.hazymorning.zuhause.design.sheet.rememberPullClose
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import kotlin.math.abs
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A page pulled past the top of its list or past its end, header and all, as a page that goes no further feels in
 * other apps: the finger moves the whole page ([offset]) against a resistance that grows with the pull, and the page
 * springs back when it lets go. Where the page loads afresh ([onRefresh]), a pull far enough down ticks, and its release
 * holds the page a little down, its mark turning ([isRefreshing]), until the page has loaded. Where it closes instead
 * ([onClose]), a pull down moves it as far as the finger, and letting go closes it as a sheet's pull does ([closing]):
 * pulled far or flung fast enough, it flies on down as it leaves.
 */
@Stable
@Suppress("LongParameterList") // The pull's measures, one parameter each.
internal class PagePull(
    private val scope: CoroutineScope,
    private val haptics: Haptics,
    private val reach: Float,
    private val trigger: Float,
    private val hold: Float,
    private val closing: PullClose,
    private val onRefresh: () -> (suspend () -> Unit)?,
    private val onClose: () -> (() -> Unit)?,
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

    // Let go to close: the page flies on by itself and takes no further pull.
    private var isThrown = false

    // A move back while the page is pulled takes the pull in before the list scrolls.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        val isBack = offset > 0f && available.y < 0f || offset < 0f && available.y > 0f
        if (isThrown || source != NestedScrollSource.UserInput || !isBack) return Offset.Zero
        settling?.cancel()
        val next = if (offset > 0f) (offset + available.y).coerceAtLeast(0f) else (offset + available.y).coerceAtMost(0f)
        val taken = next - offset
        offset = next
        return Offset(x = 0f, y = taken)
    }

    // What the list leaves at its top or end pulls the page, the less the further it is pulled already; a page that
    // closes follows the finger down all the way, as a sheet does.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (isThrown || source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        settling?.cancel()
        if (onClose() != null && available.y > 0f && offset >= 0f) {
            offset += available.y
            return Offset(x = 0f, y = available.y)
        }
        val before = offset
        val resistance = (1f - abs(offset) / reach).coerceAtLeast(LEAST_GIVE) * GIVE
        offset = (offset + available.y * resistance).coerceIn(-reach, reach)
        val canRefresh = onRefresh() != null && !isRefreshing
        if (canRefresh && before < trigger && offset >= trigger) haptics.tick()
        return Offset(x = 0f, y = available.y)
    }

    // The finger lets go: a pull far enough down closes a page that closes, a pull past the mark refreshes one that
    // loads afresh, any other springs back; a pulled page takes no fling.
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (isThrown || offset == 0f) return Velocity.Zero
        val close = onClose()
        if (close != null && offset > 0f && closing.closes(offset, available.y)) {
            isThrown = true
            settling?.cancel()
            close()
            scope.launch { closing.throwOn(offset, available.y) { offset = it } }
            return available
        }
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
                    animationSpec = Motion.move(),
                ) { value, _ -> offset = value }
            }
    }
}

/** A [PagePull] for a page, which loads afresh where [onRefresh] is given, and closes where [onClose] is. */
@Composable
internal fun rememberPagePull(onRefresh: (suspend () -> Unit)?, onClose: (() -> Unit)? = null): PagePull {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val closing = rememberPullClose()
    val refresh by rememberUpdatedState(onRefresh)
    val close by rememberUpdatedState(onClose)
    val density = LocalDensity.current
    return remember(scope, haptics, closing, density) {
        with(density) {
            PagePull(
                scope = scope,
                haptics = haptics,
                reach = Sizes.pullReach.toPx(),
                trigger = Sizes.pullRefresh.toPx(),
                hold = Sizes.pullHold.toPx(),
                closing = closing,
                onRefresh = { refresh },
                onClose = { close },
            )
        }
    }
}

// How much of the finger's way moves the page at first, and the least of it however far the page is pulled.
private const val GIVE = 0.5f
private const val LEAST_GIVE = 0.1f

// The mark turns at least this long, so that a refresh that is over at once still shows that it happened.
private const val LEAST_TURN_MILLIS = 700L
