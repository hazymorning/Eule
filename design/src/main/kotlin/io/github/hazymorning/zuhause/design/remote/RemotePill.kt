package io.github.hazymorning.zuhause.design.remote

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * Two keys of a remote as one pill, such as the volume's or the channel's: down at its start, up at its end, and
 * between them its [label] ("Volume") and its [value] ("18 %"), on the quiet face of the remote's keys. Each press is
 * felt as a key.
 */
@Composable
public fun RemotePill(
    label: String,
    downGlyph: Glyph,
    upGlyph: Glyph,
    downDescription: String,
    upDescription: String,
    onDown: () -> Unit,
    onUp: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
) {
    val colours = Zuhause.colours
    Row(
        modifier = modifier.heightIn(min = Sizes.touch).background(colours.fill, CircleShape),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PillKey(glyph = downGlyph, description = downDescription, onPress = onDown)
        Row(
            modifier = Modifier.weight(1f).semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
            horizontalArrangement = Arrangement.spacedBy(Spacing.s, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = label, style = Zuhause.type.label, colour = colours.inkSecondary, maxLines = 1)
            if (value != null) Text(text = value, style = Zuhause.type.heading, colour = colours.ink, maxLines = 1)
        }
        PillKey(glyph = upGlyph, description = upDescription, onPress = onUp)
    }
}

// One end of a pill: a square of the touch size, the sign in its middle.
@Composable
private fun PillKey(glyph: Glyph, description: String, onPress: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier =
        Modifier
            .size(Sizes.touch)
            .semantics { contentDescription = description }
            .tappable(
                onTap = {
                    haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
                    onPress()
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        GlyphIcon(glyph = glyph, tint = Zuhause.colours.ink, size = Sizes.iconSmall)
    }
}

/**
 * A round key of the remote beside its pills, such as mute or play: 48 dp, quiet while it rests and in the accent
 * while what it stands for is on ([isOn]), such as mute while the sound is off or pause while the TV plays.
 */
@Composable
public fun RemoteKeyButton(
    glyph: Glyph,
    description: String,
    onPress: () -> Unit,
    modifier: Modifier = Modifier,
    isOn: Boolean = false,
) {
    val haptics = LocalHapticFeedback.current
    RoundButton(
        glyph = glyph,
        description = description,
        onTap = {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onPress()
        },
        tone = if (isOn) RoundTone.On else RoundTone.Quiet,
        size = Sizes.stepper,
        modifier = modifier.size(Sizes.stepper),
    )
}
