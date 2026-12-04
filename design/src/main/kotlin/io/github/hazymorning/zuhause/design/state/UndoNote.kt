package io.github.hazymorning.zuhause.design.state

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric

/**
 * The quiet note after something that can be taken back, such as "All off": what happened ([text]) and Undo, in the
 * place and look of the connection note. TalkBack says it as it comes.
 */
@Composable
public fun UndoNote(text: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(concentric(Radii.key))
    Row(
        modifier =
        modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(Zuhause.controlFace, shape)
            .padding(horizontal = Spacing.m, vertical = Spacing.s),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        Text(text = text, style = Zuhause.type.label, colour = colours.textPrimary)
        TextLink(text = stringResource(R.string.control_undo), onTap = onUndo)
    }
}
