package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * An action across the width of a screen or a sheet, its [text] short and saying just what happens. The one main
 * action of its screen or sheet ([isMain]), what it is there for or the answer that goes ahead, such as Done, Activate,
 * Connect or Keep, stands in the accent, so that the eye finds it first; every other action lies on a control's face.
 * Where the action switches something, the key wears that state as its card does ([keyFace]): in the accent while what
 * it changes is on or runs ([isOn]). A change of state comes on softly. While [isPending] a ring turns beside its text
 * and further taps do nothing; while not [isEnabled] it lies on a control's face whatever it is, its words faded, and
 * takes none, as nothing that cannot be done yet wears the accent.
 */
@Composable
public fun WideButton(
    text: String,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isMain: Boolean = false,
    isOn: Boolean = false,
    isPending: Boolean = false,
    isEnabled: Boolean = true,
) {
    val isLit = isEnabled && (isMain || isOn)
    val face by animateColorAsState(keyFace(isLit), Motion.state(), label = "face")
    val ink by animateColorAsState(keyInk(isLit), Motion.state(), label = "ink")
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.control)
            .tappable(onTap = onTap, isEnabled = isEnabled && !isPending)
            .background(face, rounded(Radii.control))
            .alpha(if (isEnabled) 1f else Alphas.disabled)
            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
        horizontalArrangement = Arrangement.spacedBy(Spacing.related, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = text, style = Zuhause.type.body, colour = ink, align = TextAlign.Center)
        if (isPending) {
            Box(Modifier.size(Sizes.iconSmall).pendingRing(isPending = true, colour = ink, corner = Radii.mark))
        }
    }
}
