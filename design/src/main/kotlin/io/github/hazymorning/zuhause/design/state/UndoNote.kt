package io.github.hazymorning.zuhause.design.state

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The quiet note after something that can be taken back, such as "All off": what happened ([text]) and Undo, in the
 * place and look of the connection note. TalkBack says it as it comes.
 */
@Composable
public fun UndoNote(text: String, onUndo: () -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val shape = RoundedCornerShape(Radii.chip)
    Row(
        modifier =
        modifier
            .semantics { liveRegion = LiveRegionMode.Polite }
            .background(colours.surfaceMuted, shape)
            .border(Sizes.hairline, colours.rim, shape)
            .padding(horizontal = Spacing.chipHorizontal, vertical = Spacing.chipVertical),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        Text(text = text, style = Zuhause.type.chip, colour = colours.ink)
        TextLink(text = stringResource(R.string.control_undo), onTap = onUndo)
    }
}
