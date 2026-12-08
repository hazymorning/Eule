package io.github.hazymorning.zuhause.media

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createEmptyComposeRule
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.ByteArrayOutputStream

/**
 * A player takes the colour of the cover it shows, and no other. When the music turns to a track whose cover is still
 * on its way, the last cover stays, its own colour with it, until the next has come; then the next shows with its own
 * colour, and keeps it when it shows again from the covers kept.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CoversTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val pictures = mapOf(SUNSET to png(SUNSET_COLOUR), SEA to png(SEA_COLOUR))

    @Test
    fun aCoverOnItsWayLeavesTheLastOneWithItsOwnColourAndThenShowsWithItsOwn() {
        val coming = CompletableDeferred<Unit>()
        val covers =
            Covers(
                fetch = { path ->
                    if (path == SEA) coming.await()
                    pictures[path]
                },
                worker = Dispatchers.Unconfined,
            )
        var path by mutableStateOf(SUNSET)
        var shown: Cover? = null
        Robolectric.buildActivity(ComponentActivity::class.java).use { controller ->
            controller.setup().get().setContent {
                CompositionLocalProvider(LocalCovers provides covers) { shown = rememberCover(path) }
            }
            compose.waitForIdle()
            val sunset = checkNotNull(shown)
            path = SEA
            compose.waitForIdle()
            assertSame("while the next cover is on its way", sunset, shown)
            coming.complete(Unit)
            compose.waitForIdle()
            val sea = checkNotNull(shown)
            assertNotEquals(sunset.colour, sea.colour)
            assertEquals("once it has come", colourOf(SEA), sea.colour)
            path = SUNSET
            compose.waitForIdle()
            path = SEA
            compose.waitForIdle()
            assertEquals("once it shows again", colourOf(SEA), shown?.colour)
        }
    }

    // The colour the cover at [path] is about, weighed on its own.
    private fun colourOf(path: String): Color? =
        runBlocking { Covers(fetch = { pictures[it] }, worker = Dispatchers.Unconfined).at(path)?.colour }
}

// A picture all of [colour], as the PNG a cover comes as.
private fun png(colour: Int): ByteArray {
    val picture = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888).apply { eraseColor(colour) }
    return ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.PNG, QUALITY, it) }.toByteArray()
}

private const val SUNSET = "/api/media_player_proxy/media_player.living_room?cache=sunset"
private const val SEA = "/api/media_player_proxy/media_player.living_room?cache=sea"
private const val SUNSET_COLOUR = 0xFFE8613A.toInt()
private const val SEA_COLOUR = 0xFF1F6FA8.toInt()
private const val SIDE = 64
private const val QUALITY = 100
