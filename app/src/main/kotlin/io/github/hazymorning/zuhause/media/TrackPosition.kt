package io.github.hazymorning.zuhause.media

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.stateDescription
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.trackTime
import io.github.hazymorning.zuhause.design.trackTimeLeft
import io.github.hazymorning.zuhause.haclient.Command
import io.github.hazymorning.zuhause.haclient.ControlState
import io.github.hazymorning.zuhause.haclient.MediaPhase
import io.github.hazymorning.zuhause.haclient.elapsedAt
import kotlinx.coroutines.delay
import kotlin.math.floor
import kotlin.time.Duration.Companion.seconds

/**
 * How far [player]'s track has played, as a slider under the time played and the time left, moving on every second
 * while it plays. Where the player can seek, a drag or a tap takes the times along and seeks once let go, and the
 * slider stays where it was let go until the player follows; else it only shows. Nothing shows unless the player
 * reports the track's length and where it stood when.
 */
@Composable
internal fun TrackPosition(player: PlayerUiState, onSend: SendCommand) {
    val media = player.media
    val elapsed by rememberElapsed(media)
    var dragged by remember { mutableStateOf<Float?>(null) }
    var letGo by remember { mutableStateOf<Pair<Double, Float>?>(null) }
    val duration = media?.duration?.takeIf { it > 0 && player.isActive }
    val shown = elapsed
    if (duration == null || shown == null) return
    val canSeek = player.capabilities.canSeek
    val fraction =
        dragged
            ?: letGo?.takeIf { (from) -> from == shown }?.second
            ?: (shown / duration).toFloat().coerceIn(minimumValue = 0f, maximumValue = 1f)
    val played = floor(fraction * duration).toLong()
    val total = floor(duration).toLong()
    val change = { to: Float -> dragged = to }
    val finish = {
        dragged?.let { target ->
            letGo = shown to target
            onSend(Command.Seek(listOf(player.id), target * duration), player.subjects, true)
        }
        dragged = null
    }
    val description = stringResource(R.string.player_position)
    val state = stringResource(R.string.player_position_value, Formats.trackTime(played), Formats.trackTime(total))
    LabelledSlider(
        label = Formats.trackTime(played),
        valueText = Formats.trackTimeLeft(total - played),
        value = fraction,
        onValueChange = change,
        onValueChangeFinished = finish,
        isEnabled = canSeek,
        // Whole seconds, as the times above it count.
        resolution = total.toInt().coerceAtLeast(minimumValue = 1),
        modifier =
        Modifier.clearAndSetSemantics {
            contentDescription = description
            stateDescription = state
            progressBarRangeInfo = ProgressBarRangeInfo(current = fraction, range = 0f..1f)
            if (canSeek) {
                setProgress { target ->
                    change(target.coerceIn(minimumValue = 0f, maximumValue = 1f))
                    finish()
                    true
                }
            }
        },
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
