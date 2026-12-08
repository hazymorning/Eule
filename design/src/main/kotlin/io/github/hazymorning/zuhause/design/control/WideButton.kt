package io.github.hazymorning.zuhause.design.control

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * An action across the width of a screen or a sheet, its [text] short and saying just what happens, in the way its
 * [tone] gives it: the one main action, or a muted way past it. While [isPending] a ring turns beside its text and
 * further taps do nothing; while not [isEnabled] it stands faded and takes none.
 */
@Composable
public fun WideButton(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    tone: WideTone = WideTone.Main,
    isPending: Boolean = false,
    isEnabled: Boolean = true,
) {
    val ink = tone.ink
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touch)
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .tappable(onTap = onTap, isEnabled = isEnabled && !isPending)
            .background(tone.fill, rounded(Radii.control))
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = Zuhause.type.label, colour = ink, align = TextAlign.Center)
        if (isPending) {
            Box(Modifier.size(Sizes.iconSmall).pendingRing(isPending = true, colour = ink, corner = Radii.mark))
        }
    }
}

/** How a [WideButton] stands out. */
public enum class WideTone {
    /** Filled with the primary ink, as the accent marks only a control that is on or chosen: the one main action. */
    Main,

    /** On a control's face: the muted way past the main action, such as "Skip". */
    Quiet,
}

/** The face of a button in this tone, where it lies. */
internal val WideTone.fill: Color
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            WideTone.Main -> Zuhause.colours.textPrimary
            WideTone.Quiet -> Zuhause.controlFace
        }

/** What is drawn on a button in this tone: its words, its glyph, its turning ring. */
internal val WideTone.ink: Color
    @Composable @ReadOnlyComposable
    get() =
        when (this) {
            WideTone.Main -> Zuhause.colours.bg
            WideTone.Quiet -> Zuhause.colours.textPrimary
        }
