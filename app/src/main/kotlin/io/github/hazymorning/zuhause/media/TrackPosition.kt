package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.media.TrackProgress
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.elapsedAt
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.seconds

/**
 * How far [player]'s track has played, moving on every second while it plays, with the times played and left; a drag
 * or a tap seeks where the player can seek. Nothing shows unless the player reports the track's length and where it
 * stood when.
 */
@Composable
internal fun TrackPosition(player: PlayerUiState, onSend: SendCommand) {
    val media = player.media
    val elapsed by rememberElapsed(media)
    val duration = media?.duration?.takeIf { it > 0 && player.isActive }
    val shown = elapsed
    if (duration == null || shown == null) return
    TrackProgress(
        elapsed = shown,
        duration = duration,
        onSeek =
        { position: Double -> onSend(Command.Seek(listOf(player.id), position), player.subjects, true) }
            .takeIf { player.capabilities.canSeek },
    )
}

/**
 * How far [media] has played, in seconds, as of now and again at each whole second while it plays; null unless the
 * player reports where it stood and when.
 */
@Composable
internal fun rememberElapsed(media: ControlState.Media?): State<Double?> {
    val elapsed = remember(media) { mutableStateOf(media?.elapsedAt(System.currentTimeMillis())) }
    LaunchedEffect(media) {
        while (media?.phase == MediaPhase.Playing) {
            val now = elapsed.value ?: break
            delay((1 - now % 1).seconds)
            elapsed.value = media.elapsedAt(System.currentTimeMillis())
        }
    }
    return elapsed
}

/** Whether [media] shows how far its track has played: it reports the track's length and where it stood when. */
internal val ControlState.Media.hasProgress: Boolean
    get() = duration?.let { it > 0 } == true && position != null && positionAt != null
