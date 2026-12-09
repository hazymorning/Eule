package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
 *
 * Where a pull down closes the page instead ([back]), the pull goes back as the back gesture does ([PullBack]), its
 * progress the share of the page's [height] the page has gone: the page goes down with the finger ([lowered]) over the
 * screen beneath, which shows as soon as the pull starts. Let go moving down, or far enough down, it goes on down at
 * the finger's speed until it is gone, and back is done; else it comes back up to its place, and a finger that catches
 * it on its way pulls on from there ([closing]).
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
    private val back: () -> PullBack?,
) : NestedScrollConnection {
    /** How far the page itself is pulled, in pixels: down while positive, up while negative. */
    var offset by mutableFloatStateOf(0f)
        private set

    /** True while the page loads afresh after a pull. */
    var isRefreshing by mutableStateOf(false)
        private set

    /** How far a pull down has gone to a refresh, from 0 to 1 where its release refreshes. */
    val progress: Float get() = if (onRefresh() == null) 0f else (offset / trigger).coerceIn(0f, 1f)

    /** The page's height in pixels, the whole way down of a pull that closes it. */
    var height: Float = 0f

    private var settling: Job? = null

    /** How far down a pull that closes the page has taken it, in pixels; 0 while none does. */
    var lowered by mutableFloatStateOf(0f)
        private set

    // The pull that closes the page while one goes on.
    private var going: PullBack? = null

    // Let go to close: the page goes on by itself and takes no further pull.
    private var isThrown = false

    // A move back up while the page is pulled takes the pull in before the list scrolls.
    override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
        if (isThrown || source != NestedScrollSource.UserInput) return Offset.Zero
        val pullBack = going
        if (pullBack != null) {
            if (available.y >= 0f || lowered <= 0f) return Offset.Zero
            settling?.cancel()
            val next = (lowered + available.y).coerceAtLeast(0f)
            val taken = next - lowered
            goTo(pullBack, next)
            return Offset(x = 0f, y = taken)
        }
        val isBack = offset > 0f && available.y < 0f || offset < 0f && available.y > 0f
        if (!isBack) return Offset.Zero
        settling?.cancel()
        val next = if (offset > 0f) (offset + available.y).coerceAtLeast(0f) else (offset + available.y).coerceAtMost(0f)
        val taken = next - offset
        offset = next
        return Offset(x = 0f, y = taken)
    }

    // What the list leaves at its top or end pulls the page: a page that closes goes down with the finger all the way,
    // any other moves the less the further it is pulled already.
    override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
        if (isThrown || source != NestedScrollSource.UserInput || available.y == 0f) return Offset.Zero
        settling?.cancel()
        val pullBack = going ?: back()?.takeIf { available.y > 0f && offset == 0f && height > 0f && it.canGoBack }
        if (pullBack != null) {
            if (going == null) {
                going = pullBack
                lowered = 0f
                pullBack.start()
            }
            goTo(pullBack, lowered + available.y)
            return Offset(x = 0f, y = available.y)
        }
        val before = offset
        val resistance = (1f - abs(offset) / reach).coerceAtLeast(LEAST_GIVE) * GIVE
        offset = (offset + available.y * resistance).coerceIn(-reach, reach)
        val canRefresh = onRefresh() != null && !isRefreshing
        if (canRefresh && before < trigger && offset >= trigger) haptics.tick()
        return Offset(x = 0f, y = available.y)
    }

    // The finger lets go: a pull that closes the page goes on or comes back, a pull past the mark refreshes a page that
    // loads afresh, any other springs back; a pulled page takes no fling.
    override suspend fun onPreFling(available: Velocity): Velocity {
        if (isThrown) return available
        val pullBack = going
        if (pullBack != null && lowered > 0f) {
            letGo(pullBack, available.y)
            return available
        }
        // A pull taken all the way back before letting go ends there, and the list flings as it would.
        if (pullBack != null) leave()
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

    /** The page leaves the screens: a pull that closes it and still goes on goes no further. */
    fun leave() {
        settling?.cancel()
        going?.cancel()
        going = null
        lowered = 0f
    }

    private fun goTo(pullBack: PullBack, to: Float) {
        lowered = to
        pullBack.move((to / height).coerceIn(0f, 1f))
    }

    // Let go at [velocity]: the page goes on down until it is gone, and back is done, or comes back up to its place,
    // where the pull ends unless a finger has caught the page on its way.
    private fun letGo(pullBack: PullBack, velocity: Float) {
        settling?.cancel()
        if (closing.closes(lowered, velocity)) {
            isThrown = true
            scope.launch {
                closing.throwOff(lowered, velocity, height) { goTo(pullBack, it) }
                going = null
                isThrown = false
                pullBack.complete()
            }
        } else {
            settling =
                scope.launch {
                    animate(
                        initialValue = lowered,
                        targetValue = 0f,
                        initialVelocity = velocity,
                        animationSpec = Motion.move(),
                    ) { value, _ -> goTo(pullBack, value) }
                    going = null
                    pullBack.cancel()
                }
        }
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

/**
 * A [PagePull] for a page, which loads afresh where [onRefresh] is given, and where [closes] goes back on a pull down
 * as the back gesture does, while there is something beneath it to go back to.
 */
@Composable
internal fun rememberPagePull(onRefresh: (suspend () -> Unit)?, closes: Boolean = false): PagePull {
    val scope = rememberCoroutineScope()
    val haptics = rememberHaptics()
    val closing = rememberPullClose()
    val refresh by rememberUpdatedState(onRefresh)
    val back = rememberPullBack()
    val pullBack by rememberUpdatedState(back.takeIf { closes })
    val density = LocalDensity.current
    val pull =
        remember(scope, haptics, closing, density) {
            with(density) {
                PagePull(
                    scope = scope,
                    haptics = haptics,
                    reach = Sizes.pullReach.toPx(),
                    trigger = Sizes.pullRefresh.toPx(),
                    hold = Sizes.pullHold.toPx(),
                    closing = closing,
                    onRefresh = { refresh },
                    back = { pullBack },
                )
            }
        }
    DisposableEffect(pull) { onDispose { pull.leave() } }
    return pull
}

// How much of the finger's way moves the page at first, and the least of it however far the page is pulled.
private const val GIVE = 0.5f
private const val LEAST_GIVE = 0.1f

// The mark turns at least this long, so that a refresh that is over at once still shows that it happened.
private const val LEAST_TURN_MILLIS = 700L
