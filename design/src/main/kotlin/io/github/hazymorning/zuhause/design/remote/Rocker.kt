package io.github.hazymorning.zuhause.design.remote

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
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
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raised
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A vertical rocker as a remote has one for the volume or the channel: up at the top, [label] ("VOL") and its [value]
 * in the middle, down at the foot, on a raised surface. Each press is felt as a key.
 */
@Composable
public fun Rocker(
    label: String,
    upGlyph: Glyph,
    downGlyph: Glyph,
    upDescription: String,
    downDescription: String,
    onUp: () -> Unit,
    onDown: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
) {
    val colours = Zuhause.colours
    Column(
        modifier =
        modifier
            .height(Sizes.rocker)
            .raised(RoundedCornerShape(Radii.rocker))
            .padding(vertical = Spacing.xs),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        RockerKey(glyph = upGlyph, description = upDescription, onPress = onUp)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        ) {
            Text(text = label, style = Zuhause.type.small, colour = colours.inkTertiary, maxLines = 1)
            if (value != null) Text(text = value, style = Zuhause.type.label, colour = colours.ink, maxLines = 1)
        }
        RockerKey(glyph = downGlyph, description = downDescription, onPress = onDown)
    }
}

@Composable
private fun RockerKey(glyph: Glyph, description: String, onPress: () -> Unit) {
    val haptics = LocalHapticFeedback.current
    Box(
        modifier =
        Modifier
            .fillMaxWidth()
            .height(Sizes.button)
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

/** A round key of the remote beside its rockers, such as mute or play: passive, 48 dp. */
@Composable
public fun RemoteKeyButton(glyph: Glyph, description: String, onPress: () -> Unit, modifier: Modifier = Modifier) {
    val haptics = LocalHapticFeedback.current
    RoundButton(
        glyph = glyph,
        description = description,
        onTap = {
            haptics.performHapticFeedback(HapticFeedbackType.VirtualKey)
            onPress()
        },
        tone = RoundTone.Quiet,
        size = Sizes.stepper,
        modifier = modifier.size(Sizes.stepper),
    )
}
