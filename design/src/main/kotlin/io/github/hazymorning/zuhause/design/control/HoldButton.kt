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
 * A wide button that runs [onHeld] after a hold of about a second, for what should not happen by a slip, such as
 * unlocking a door or closing a garage; as tall as every control ([Sizes.control]), with a control's corners
 * ([Radii.control]), as every wide button. It wears the state of what it switches, as every key does ([keyFace]): in
 * the accent while that is open or unlocked ([isOn]), else on a control's face. While the finger stays, the face it
 * will have once the hold has run sweeps across it, as a slider fills, so that the hold shows where it leads. Its
 * [label] says what the hold does ("Hold to unlock"), beside its [glyph] where it has one, so that no line beside it
 * needs to. Neither way is a warning: the red marks real problems only. While not [isEnabled] it lies on a control's
 * face whatever it is, its words faded, and takes no hold.
 */
@Composable
public fun HoldButton(
    label: String,
    onHeld: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: Glyph? = null,
    isOn: Boolean = false,
    isEnabled: Boolean = true,
) {
    val progress = rememberHoldProgress()
    val isLit = isEnabled && isOn
    val face = keyFace(isLit)
    val sweep = keyFace(!isLit)
    val shape = rounded(Radii.control)
    val inkNow = keyInk(if (progress.value > HALF) !isLit else isLit)
    val hold = if (isEnabled) Modifier.holdToRun(progress = progress, description = label, onHeld = onHeld) else Modifier
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.control)
            .then(hold)
            .clip(shape)
            .background(face)
            .drawBehind { drawRect(color = sweep, size = size.copy(width = size.width * progress.value)) }
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) GlyphIcon(glyph = glyph, tint = inkNow)
        Text(text = label, style = Zuhause.type.body, colour = inkNow, align = TextAlign.Center)
    }
}

private const val HALF = 0.5f
