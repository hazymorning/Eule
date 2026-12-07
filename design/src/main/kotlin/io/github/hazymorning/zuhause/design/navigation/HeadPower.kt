package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.runtime.Composable
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.theme.Sizes

/**
 * The power button of a head, which turns off all that is on under it at once: a room's in its bar, there in every
 * room with lights or players, and Lights' at the end of its tab's head, there while the home has lights.
 * [onTurnOff] is null while all is off already. It is in the accent only while something under it [isActive], a light
 * on or music playing, and grey while all is at rest, as an idle player leaves it. [state] says which, for TalkBack.
 */
public data class HeadPower(
    public val description: String,
    public val state: String,
    public val onTurnOff: (() -> Unit)?,
    public val isActive: Boolean,
    public val isPending: Boolean = false,
)

/**
 * A head's [power] button, a head's round button in its place at the end of the head: in the accent while something is
 * on, else grey, or a dark disc on a picture ([isOnPicture]); it takes no tap while all is off.
 */
@Composable
public fun HeadPowerButton(power: HeadPower, isOnPicture: Boolean = false) {
    RoundButton(
        glyph = Glyph.Power,
        description = power.description,
        onTap = power.onTurnOff,
        tone =
        when {
            power.isActive -> RoundTone.On
            isOnPicture -> RoundTone.PhotoDark
            else -> RoundTone.Off
        },
        size = Sizes.headerButton,
        isPending = power.isPending,
        state = power.state,
    )
}
