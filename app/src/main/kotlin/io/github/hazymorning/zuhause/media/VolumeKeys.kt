package io.github.hazymorning.zuhause.media

import android.view.KeyEvent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.hazymorning.zuhause.SendCommand
import io.github.hazymorning.zuhause.design.Steps
import io.github.hazymorning.zuhause.design.control.SliderLevel
import io.github.hazymorning.zuhause.feature.PlayerUiState
import io.github.hazymorning.zuhause.haclient.Command

/**
 * Where the phone's volume keys go: to the volume of the player a screen or sheet shows, while it is shown and can take
 * them, else to the phone. Of the screens and sheets shown, the one that came last takes them, so a sheet takes them
 * from the screen beneath it. The activity passes its key events in.
 */
class VolumeKeys {
    private val targets = mutableListOf<Target>()
    private val taken = mutableSetOf<Int>()

    /**
     * A player's volume, turned up, or down unless isUp; isUse is false for a key held down and repeating. It says
     * whether it took the step.
     */
    fun interface Target {
        fun step(isUp: Boolean, isUse: Boolean): Boolean
    }

    /** Whether a key went to a player's volume; the phone's own volume then stays as it is. */
    fun onKeyDown(event: KeyEvent): Boolean {
        val isUp =
            when (event.keyCode) {
                KeyEvent.KEYCODE_VOLUME_UP -> true
                KeyEvent.KEYCODE_VOLUME_DOWN -> false
                else -> null
            }
        val isTaken = isUp != null && targets.lastOrNull()?.step(isUp, isUse = event.repeatCount == 0) == true
        if (isTaken) taken += event.keyCode
        return isTaken
    }

    /** Whether the key's press went to a player's volume, so its release does too. */
    fun onKeyUp(event: KeyEvent): Boolean = taken.remove(event.keyCode)

    internal fun add(target: Target) {
        targets += target
    }

    internal fun remove(target: Target) {
        targets -= target
    }
}

/** The activity's [VolumeKeys]; outside the app's screens (a render) a set of its own that no key reaches. */
val LocalVolumeKeys = staticCompositionLocalOf { VolumeKeys() }

/** Takes the phone's volume keys while this is composed, for [target]; null passes them to the phone. */
@Composable
internal fun VolumeKeysTo(target: VolumeKeys.Target?) {
    val keys = LocalVolumeKeys.current
    val latest by rememberUpdatedState(target)
    DisposableEffect(keys) {
        val taking = VolumeKeys.Target { isUp, isUse -> latest?.step(isUp, isUse) == true }
        keys.add(taking)
        onDispose { keys.remove(taking) }
    }
}

/** [player]'s volume for the keys: its own step where it has one, else a set by `Steps.volume`. */
internal fun volumeKeysOf(player: PlayerUiState, onSend: SendCommand): VolumeKeys.Target =
    VolumeKeys.Target { isUp, isUse ->
        val step = volumeStep(player, isUp)
        step?.let { onSend(it, player.subjects, isUse) }
        step != null
    }

/** A [group]'s volume for the keys: its [level] while more than one speaker plays in it, else its speaker's own. */
internal fun volumeKeysOf(group: SpeakerGroupUiState, level: SliderLevel?, onSend: SendCommand): VolumeKeys.Target =
    level?.takeIf { group.isGroup }?.let { volumeKeysOf(it) } ?: volumeKeysOf(group.leader, onSend)

/** A volume [level], such as a group's, moved by `Steps.volume` for the keys. */
internal fun volumeKeysOf(level: SliderLevel): VolumeKeys.Target =
    VolumeKeys.Target { isUp, _ ->
        level.onChange(stepped(level.value.toDouble(), isUp).toFloat())
        level.onChangeFinished()
        true
    }

// One press on [player]'s volume: its own step where it has one, else the set one; none while it is off or reports no
// volume to change.
internal fun volumeStep(player: PlayerUiState, isUp: Boolean): Command? {
    val volume = player.media?.volume
    val capabilities = player.capabilities
    return when {
        player.isOff -> null
        capabilities.canStepVolume -> Command.StepVolume(listOf(player.id), isUp)
        capabilities.canSetVolume && volume != null -> Command.SetVolume(listOf(player.id), stepped(volume, isUp))
        else -> null
    }
}

private fun stepped(volume: Double, isUp: Boolean): Double =
    (volume + if (isUp) Steps.volume else -Steps.volume).coerceIn(minimumValue = 0.0, maximumValue = 1.0)
