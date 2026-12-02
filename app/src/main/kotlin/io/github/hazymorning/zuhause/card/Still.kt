package io.github.hazymorning.zuhause.card

import android.graphics.BitmapFactory
import android.os.SystemClock
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.haclient.ControlId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.time.Duration

/**
 * A camera's still: when it was taken, in epoch milliseconds, and when it came on the phone's clock that never jumps
 * ([fetchedAt], in `SystemClock.elapsedRealtime` milliseconds), which says how old it is.
 */
data class Still(val image: ImageBitmap, val takenAt: Long, val fetchedAt: Long)

/** Fetches a camera's still from Home Assistant; outside the app's screens (a render) there is none. */
val LocalStills = staticCompositionLocalOf<suspend (ControlId) -> ByteArray?> { { null } }

/**
 * The latest still of [control]: at once the one its card or its sheet fetched last, then fetched again through
 * [fetch] whenever it is [every] old, while this is shown, the app is on screen and [isActive]. A try that brings none
 * is made again after [every].
 */
@Composable
internal fun rememberStill(
    control: ControlId,
    every: Duration,
    fetch: suspend (ControlId) -> ByteArray?,
    isActive: Boolean = true,
): StillState {
    var state by remember(control) { mutableStateOf(StillState(stills.get(control))) }
    val fetcher by rememberUpdatedState(fetch)
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(control, every, isActive) {
        if (isActive) {
            lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
                keepFresh(control = control, every = every, fetch = { fetcher(it) }, shown = { state }) { state = it }
            }
        }
    }
    return state
}

// Shows the camera's latest still whenever it is new, and fetches one whenever the latest is [every] old.
private suspend fun keepFresh(
    control: ControlId,
    every: Duration,
    fetch: suspend (ControlId) -> ByteArray?,
    shown: () -> StillState,
    show: (StillState) -> Unit,
) {
    while (true) {
        val known = stills.get(control)
        if (known != null && known != shown().still) show(StillState(known))
        val left = known?.run { fetchedAt + every.inWholeMilliseconds - SystemClock.elapsedRealtime() } ?: 0
        val fetched = if (left > 0) null else fresh(control, every, fetch)
        when {
            left > 0 -> delay(left)
            fetched != null -> show(StillState(fetched))
            else -> show(shown().copy(isMissing = true)).also { delay(every) }
        }
    }
}

// The camera's still, fetched now unless another fetch brought one within [every] while this waited for it; null when
// none came.
private suspend fun fresh(control: ControlId, every: Duration, fetch: suspend (ControlId) -> ByteArray?): Still? =
    locks.getOrPut(control) { Mutex() }.withLock {
        val now = SystemClock.elapsedRealtime()
        stills.get(control)?.takeIf { now - it.fetchedAt < every.inWholeMilliseconds } ?: fetched(control, fetch)
    }

private suspend fun fetched(control: ControlId, fetch: suspend (ControlId) -> ByteArray?): Still? {
    val image = fetch(control)?.let { decoded(it) }
    val still =
        image?.let { fresh ->
            Still(image = fresh, takenAt = System.currentTimeMillis(), fetchedAt = SystemClock.elapsedRealtime())
        }
    if (still != null) stills.put(control, still)
    return still
}

// A still decoded off the main thread, no larger than it needs to be across a phone: a camera's full resolution can
// be several times that.
@Suppress("InjectDispatcher") // Decoding a still is CPU work, put on Default here.
private suspend fun decoded(bytes: ByteArray): ImageBitmap? =
    withContext(Dispatchers.Default) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        val sample = sampleSize(longSide = maxOf(a = bounds.outWidth, b = bounds.outHeight))
        val options = BitmapFactory.Options().apply { inSampleSize = sample }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.asImageBitmap()
    }

// The largest power of two that keeps the long side at least as long as a stored picture's.
private fun sampleSize(longSide: Int): Int {
    var size = 1
    while (longSide / (size + size) >= Pictures.storedLongSide) size += size
    return size
}

// The latest still of each camera, shared by its card and its sheet, and the lock each fetch takes.
private val stills = LruCache<ControlId, Still>(Pictures.stillsKept)
private val locks = mutableMapOf<ControlId, Mutex>()
