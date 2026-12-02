package io.github.hazymorning.zuhause.media

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.share
import io.github.hazymorning.zuhause.design.theme.Pictures
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.MediaPhase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext

/** Fetches a picture from Home Assistant by its path; outside the app's screens (a render) there is none. */
val LocalPictures = staticCompositionLocalOf<suspend (String) -> ByteArray?> { { null } }

/**
 * [player]'s volume as a slider. A drag moves it at once and sends at most once per `Timing.brightnessInterval`, as no
 * use of its own; its end is sent as one.
 */
@Composable
internal fun rememberVolume(player: PlayerUiState, onSend: SendCommand): CardLevel {
    val dragged = remember(player.id) { MutableStateFlow<Float?>(null) }
    val send by rememberUpdatedState { volume: Float, isUse: Boolean ->
        onSend(Command.SetVolume(listOf(player.id), volume.toDouble()), player.subjects, isUse)
    }
    LaunchedEffect(dragged) {
        dragged.filterNotNull().collect { volume ->
            send(volume, false)
            delay(Timing.brightnessInterval)
        }
    }
    val drag by dragged.collectAsState()
    val value = drag ?: player.media?.volume?.toFloat() ?: 0f
    return CardLevel(
        value = value,
        valueText = Formats.share(value.toDouble(), LocalConfiguration.current.locales[0]),
        onChange = { dragged.value = it },
        onChangeFinished = {
            dragged.value?.let { send(it, true) }
            dragged.value = null
        },
    )
}

/**
 * The volume of a [group] that plays together: its loudest speaker's. A drag scales each speaker's volume by one
 * factor from where it began, so their balance stays and none is cut off at the top; it sends as [rememberVolume]
 * does. A group player has a volume of its own, which it spreads over its members itself. Null when no volume can be
 * set.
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
    val start = remember { mutableStateOf<Map<PlayerUiState, Double>?>(null) }
    val dragged = remember { MutableStateFlow<Float?>(null) }
    val send by rememberUpdatedState { level: Float, isUse: Boolean ->
        scaled(start.value ?: volumes, level.toDouble()).entries.forEachIndexed { index, (speaker, volume) ->
            onSend(Command.SetVolume(listOf(speaker.id), volume), speaker.subjects, isUse && index == 0)
        }
    }
    LaunchedEffect(dragged) {
        dragged.filterNotNull().collect { level ->
            send(level, false)
            delay(Timing.brightnessInterval)
        }
    }
    val drag by dragged.collectAsState()
    val value = drag ?: volumes.values.maxOrNull()?.toFloat()
    val locale = LocalConfiguration.current.locales[0]
    return value?.let { shown ->
        CardLevel(
            value = shown,
            valueText = Formats.share(shown.toDouble(), locale),
            onChange = { level ->
                if (start.value == null) start.value = volumes
                dragged.value = level
            },
            onChangeFinished = {
                val end = dragged.value
                if (end != null) send(end, true)
                dragged.value = null
                start.value = null
            },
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
 * wherever it appears again; the last one stays until the next has arrived.
 */
@Composable
internal fun rememberCover(path: String?): ImageBitmap? {
    val pictures = LocalPictures.current
    var cover by remember { mutableStateOf(path?.let(covers::get)) }
    LaunchedEffect(path) { cover = path?.let { covers.get(it) ?: fetched(it, pictures) } }
    return cover
}

// Decoded covers by path, shared by the player bar, the cards and the sheet.
private val covers = LruCache<String, ImageBitmap>(Pictures.coversKept)

private suspend fun fetched(path: String, pictures: suspend (String) -> ByteArray?): ImageBitmap? =
    pictures(path)?.let { decoded(it) }?.also { covers.put(path, it) }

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

/** A [group]'s name: its leader's, with how many more speakers play along; a group player's own. */
@Composable
internal fun nameOf(group: SpeakerGroupUiState): String {
    val more = group.speakers.size - 1
    return if (more > 0 && !group.leader.capabilities.isGroup) {
        stringResource(R.string.player_with_others, group.leader.name, more)
    } else {
        group.leader.name
    }
}

/** Play or pause, on the leader for a member that takes neither itself; a player that is off is turned on. */
internal fun playPause(player: PlayerUiState): Command {
    val controls = listOf(player.playback)
    return when {
        player.isPlaying -> Command.Pause(controls)
        player.isOff && player.capabilities.canSwitch -> Command.TurnOn(listOf(player.id))
        else -> Command.Play(controls)
    }
}
