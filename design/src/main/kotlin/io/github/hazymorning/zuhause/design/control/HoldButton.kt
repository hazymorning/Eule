package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded

/**
 * A wide button that runs [onHeld] after a hold of about a second, for locking and unlocking; on a control's face, with
 * a control's corners ([Radii.control]) and a touch's height as every wide button, the accent sweeps across it while
 * the finger stays, as a slider fills. Its [label] says what the hold does, beside its [glyph] where it has one. Neither
 * way is a warning: the red marks real problems only. While not [isEnabled] it stands faded and takes no hold.
 */
@Composable
public fun HoldButton(
    label: String,
    onHeld: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    isEnabled: Boolean = true,
) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val face = Zuhause.controlFace
    val sweep = colours.accent
    val shape = rounded(Radii.control)
    val inkNow = if (progress.value > HALF) colours.onAccent else colours.textPrimary
    val hold = if (isEnabled) Modifier.holdToRun(progress = progress, description = label, onHeld = onHeld) else Modifier
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .then(hold)
            .clip(shape)
            .background(face)
            .drawBehind { drawRect(color = sweep, size = size.copy(width = size.width * progress.value)) }
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) GlyphIcon(glyph = glyph, tint = inkNow)
        Text(text = label, style = Zuhause.type.label, colour = inkNow, align = TextAlign.Center)
    }
}

private const val HALF = 0.5f
