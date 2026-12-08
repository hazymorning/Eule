package io.github.hazymorning.zuhause.media

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.scale
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.design.theme.coverColour
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** A cover as the players show it: its [image], and the colour it is about ([colour]), null where it is about none. */
@Immutable
internal class Cover(val image: ImageBitmap, val colour: Color?)

/**
 * The covers of the players, shared by the player bar, the cards and Music. Each is fetched from Home Assistant by its
 * path ([fetch]), then decoded and weighed for the colour it is about on [worker], off the main thread, picture and
 * colour together, once: it is kept for a while, so that it shows at once wherever it appears again. A picture that is
 * black all over, as a TV's picture of its screen while an app keeps what it shows from being pictured, is no cover,
 * and is not fetched again.
 */
class Covers(
    private val fetch: suspend (String) -> ByteArray?,
    private val worker: CoroutineDispatcher = Dispatchers.Default,
) {
    private val kept = LruCache<String, Cover>(Pictures.coversKept)
    private val blanks = LruCache<String, Boolean>(Pictures.coversKept)

    /** The cover at [path] as it was kept, null where it has not come yet. */
    internal fun keptAt(path: String): Cover? = kept.get(path)

    /** The cover at [path]: the one kept, else fetched now; null where none comes or its picture is black all over. */
    internal suspend fun at(path: String): Cover? {
        kept.get(path)?.let { return it }
        if (blanks.get(path) != null) return null
        val bytes = fetch(path) ?: return null
        return withContext(worker) {
            val image = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
            when {
                image == null -> null
                isBlank(image) -> null.also { blanks.put(path, true) }
                else -> Cover(image = image, colour = colourOf(image)).also { kept.put(path, it) }
            }
        }
    }
}

/** The players' covers; outside the app's screens (a render) none comes. */
val LocalCovers = staticCompositionLocalOf { Covers(fetch = { null }) }

/**
 * The cover at [path] ([LocalCovers]): at once where it is kept, else once it has come. The last one stays until the
 * next has come, and its colour with it: the colour a player takes is always that of the cover it shows, never one
 * cover's beside the next one's picture.
 */
@Composable
internal fun rememberCover(path: String?): Cover? {
    val covers = LocalCovers.current
    var cover by remember { mutableStateOf(path?.let(covers::keptAt)) }
    LaunchedEffect(path, covers) { cover = path?.let { covers.at(it) } }
    return cover
}

// The colour [image] is about ([coverColour]), found on it scaled down to a few hundred pixels, which tell what it is
// about as well as all of them do; null for a picture with next to no colour.
private fun colourOf(image: ImageBitmap): Color? = coverColour(samplesOf(image, Pictures.coverSample))

// Whether [cover] is black all over: no sample of it brighter than [BLANK] in any channel.
private fun isBlank(cover: ImageBitmap): Boolean =
    samplesOf(cover, BLANK_SAMPLE).all { sample ->
        maxOf(sample shr RED and CHANNEL, sample shr GREEN and CHANNEL, sample and CHANNEL) <= BLANK
    }

// [cover] scaled down to [side] pixels a side, read row by row.
private fun samplesOf(cover: ImageBitmap, side: Int): IntArray {
    val small = cover.asAndroidBitmap().scale(side, side)
    return IntArray(side * side).also { small.getPixels(it, 0, side, 0, 0, side, side) }
}

// A cover is weighed for blackness on this many samples a side; a channel at most this bright is black.
private const val BLANK_SAMPLE = 16
private const val BLANK = 16
private const val CHANNEL = 0xFF
private const val RED = 16
private const val GREEN = 8
