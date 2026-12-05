package io.github.hazymorning.zuhause.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.isSpecified
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.rememberSliderValue
import io.github.hazymorning.zuhause.design.share
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.design.theme.coverColour
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.MediaPhase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Fetches a picture from Home Assistant by its path; outside the app's screens (a render) there is none. */
val LocalPictures = staticCompositionLocalOf<suspend (String) -> ByteArray?> { { null } }

/**
 * [player]'s volume as a protected slider. The speaker follows the finger at most every `Timing.followInterval`, so
 * the volume can be set by ear, and the value where the finger lifts is sent once more, as the use; until the player
 * reports the new volume, the slider stays where it was let go.
 */
@Composable
internal fun rememberVolume(player: PlayerUiState, onSend: SendCommand): CardLevel {
    val send = { level: Float, isUse: Boolean ->
        onSend(Command.SetVolume(listOf(player.id), level.toDouble()), player.subjects, isUse)
    }
    val volume =
        key(player.id) {
            rememberSliderValue(
                reported = player.media?.volume?.toFloat() ?: 0f,
                commit = { send(it, true) },
                preview = { send(it, false) },
            )
        }
    return CardLevel(
        value = volume.value,
        valueText = Formats.share(volume.value.toDouble(), LocalConfiguration.current.locales[0]),
        onChange = volume::change,
        onChangeFinished = volume::finish,
        isProtected = true,
    )
}

/**
 * The volume of a [group] that plays together: its loudest speaker's. Each speaker's volume is scaled by one factor,
 * so their balance stays and none is cut off at the top; it moves and sends as [rememberVolume] does. A group player
 * has a volume of its own, which it spreads over its members itself. Null when no volume can be set.
 */
@Composable
internal fun rememberGroupVolume(group: SpeakerGroupUiState, onSend: SendCommand): CardLevel? =
    if (group.leader.capabilities.isGroup || !group.isGroup) {
        val leader = group.leader
        val canSet = leader.capabilities.canSetVolume && leader.media?.volume != null
        rememberVolume(leader, onSend).takeIf { canSet }
    } else {
        rememberSpeakersVolume(group.speakers, onSend)
    }

@Composable
private fun rememberSpeakersVolume(speakers: List<PlayerUiState>, onSend: SendCommand): CardLevel? {
    val volumes =
        speakers
            .filter { it.capabilities.canSetVolume }
            .mapNotNull { speaker -> speaker.media?.volume?.let { speaker to it } }
            .toMap()
    val loudest = volumes.values.maxOrNull()
    // The balance the speakers had when the finger came down: each value of one drag scales it, so the balance stays
    // when the drag passes 0 or the speakers round the volumes they followed on the way.
    var balance by remember { mutableStateOf<Map<PlayerUiState, Double>?>(null) }
    // Each speaker's own volume; only the first command of the one when the finger lifts is the use.
    val send = { level: Float, isUse: Boolean ->
        scaled(balance ?: volumes, level.toDouble()).entries.forEachIndexed { index, (speaker, toVolume) ->
            onSend(Command.SetVolume(listOf(speaker.id), toVolume), speaker.subjects, isUse && index == 0)
        }
    }
    val volume =
        rememberSliderValue(
            reported = loudest?.toFloat() ?: 0f,
            commit = { send(it, true) },
            preview = { send(it, false) },
        )
    val locale = LocalConfiguration.current.locales[0]
    return loudest?.let {
        CardLevel(
            value = volume.value,
            valueText = Formats.share(volume.value.toDouble(), locale),
            onChange = { level ->
                if (balance == null) balance = volumes
                volume.change(level)
            },
            onChangeFinished = {
                volume.finish()
                balance = null
            },
            isProtected = true,
        )
    }
}

// Each volume by the factor that takes the loudest to [level]; from silence, each takes [level].
private fun <T> scaled(volumes: Map<T, Double>, level: Double): Map<T, Double> {
    val loudest = volumes.values.maxOrNull() ?: 0.0
    return volumes.mapValues { (_, volume) -> if (loudest > 0.0) volume * level / loudest else level }
}

/**
 * The cover at [path], fetched and decoded off the main thread once and then kept for a while, so it shows at once
 * wherever it appears again; the last one stays until the next has arrived. A picture that is black all over, as a
 * TV's picture of its screen while an app keeps what it shows from being pictured, is no cover: the player shows its
 * quiet face instead.
 */
@Composable
internal fun rememberCover(path: String?): ImageBitmap? {
    val pictures = LocalPictures.current
    var cover by remember { mutableStateOf(path?.let(covers::get)) }
    LaunchedEffect(path) {
        cover = path?.let { covers.get(it) ?: it.takeIf { blanks.get(it) == null }?.let { fetched(it, pictures) } }
    }
    return cover
}

// Decoded covers by path, shared by the player bar, the cards and Music, and the paths of the pictures that are black
// all over, so that they are not fetched again.
private val covers = LruCache<String, ImageBitmap>(Pictures.coversKept)
private val blanks = LruCache<String, Boolean>(Pictures.coversKept)

/**
 * The colour [cover] is about, which its player takes for its accent and tints its page by ([coverColour]): found off
 * the main thread once and then kept with the cover's [path]; null until it is found, and for a cover with next to no
 * colour.
 */
@Composable
internal fun rememberCoverColour(path: String?, cover: ImageBitmap?): Color? {
    var seed by remember { mutableStateOf(path?.let(seeds::get)) }
    LaunchedEffect(path, cover) {
        seed =
            when {
                path == null || cover == null -> null
                else -> seeds.get(path) ?: seedOf(cover).also { seeds.put(path, it) }
            }
    }
    return seed?.takeIf { it.isSpecified }
}

// What each cover is about, by its path; a cover that is about no colour is kept as no colour, so it is not weighed
// again.
private val seeds = LruCache<String, Color>(Pictures.coversKept)

// The cover scaled down to a few hundred pixels, which tell what it is about as well as all of them do.
private suspend fun seedOf(cover: ImageBitmap, dispatcher: CoroutineDispatcher = Dispatchers.Default): Color =
    withContext(dispatcher) {
        val small = Bitmap.createScaledBitmap(cover.asAndroidBitmap(), Pictures.coverSample, Pictures.coverSample, true)
        val pixels = IntArray(Pictures.coverSample * Pictures.coverSample)
        small.getPixels(pixels, 0, Pictures.coverSample, 0, 0, Pictures.coverSample, Pictures.coverSample)
        coverColour(pixels) ?: Color.Unspecified
    }

private suspend fun fetched(path: String, pictures: suspend (String) -> ByteArray?): ImageBitmap? {
    val cover = pictures(path)?.let { decoded(it) } ?: return null
    return if (isBlank(cover)) {
        blanks.put(path, true)
        null
    } else {
        cover.also { covers.put(path, it) }
    }
}

// Whether [cover] is black all over: no sample of it brighter than [BLANK] in any channel.
private suspend fun isBlank(cover: ImageBitmap, dispatcher: CoroutineDispatcher = Dispatchers.Default): Boolean =
    withContext(dispatcher) {
        val small = Bitmap.createScaledBitmap(cover.asAndroidBitmap(), BLANK_SAMPLE, BLANK_SAMPLE, true)
        val pixels = IntArray(BLANK_SAMPLE * BLANK_SAMPLE)
        small.getPixels(pixels, 0, BLANK_SAMPLE, 0, 0, BLANK_SAMPLE, BLANK_SAMPLE)
        pixels.all { maxOf(it shr RED and CHANNEL, it shr GREEN and CHANNEL, it and CHANNEL) <= BLANK }
    }

// A cover is weighed for blackness on this many samples a side; a channel at most this bright is black.
private const val BLANK_SAMPLE = 16
private const val BLANK = 16
private const val CHANNEL = 0xFF
private const val RED = 16
private const val GREEN = 8

private suspend fun decoded(bytes: ByteArray, dispatcher: CoroutineDispatcher = Dispatchers.Default): ImageBitmap? =
    withContext(dispatcher) { BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap() }

/** What [player] plays, the source a TV shows, or why it shows nothing. */
@Composable
internal fun titleOf(player: PlayerUiState): String =
    player.media?.title?.takeIf { player.isActive }
        ?: player.media?.source?.takeIf { !player.isOff }
        ?: stringResource(
            when {
                player.media == null -> R.string.connection_unreachable
                player.media.phase == MediaPhase.Off -> R.string.card_off
                else -> R.string.player_idle
            },
        )

/** Skips [player] to the next track; null where it cannot or is off. */
internal fun nextOf(player: PlayerUiState, onSend: SendCommand): (() -> Unit)? =
    { onSend(Command.SkipNext(listOf(player.id)), player.subjects, true) }
        .takeIf { player.capabilities.canSkipNext && player.isActive }

/** Play or pause, on the leader for a member that takes neither itself; a player that is off is turned on. */
internal fun playPause(player: PlayerUiState): Command {
    val controls = listOf(player.playback)
    return when {
        player.isPlaying -> Command.Pause(controls)
        player.isOff && player.capabilities.canSwitch -> Command.TurnOn(listOf(player.id))
        else -> Command.Play(controls)
    }
}
