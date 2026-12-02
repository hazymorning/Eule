package io.github.hazymorning.zuhause.media

import android.graphics.BitmapFactory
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

/** The cover at [path], fetched off the main thread; the last one stays until the next has arrived. */
@Composable
internal fun rememberCover(path: String?): ImageBitmap? {
    val pictures = LocalPictures.current
    var cover by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(path) { cover = path?.let { pictures(it) }?.let { decoded(it) } }
    return cover
}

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

/** [player]'s name, with how many play along with it. */
@Composable
internal fun nameWithGroup(player: PlayerUiState): String =
    if (player.groupSize > 1) {
        stringResource(R.string.player_with_others, player.name, player.groupSize - 1)
    } else {
        player.name
    }

/** Play or pause; a player that is off is turned on. */
internal fun playPause(player: PlayerUiState): Command {
    val controls = listOf(player.id)
    return when {
        player.isPlaying -> Command.Pause(controls)
        player.isOff && player.capabilities.canSwitch -> Command.TurnOn(controls)
        else -> Command.Play(controls)
    }
}
