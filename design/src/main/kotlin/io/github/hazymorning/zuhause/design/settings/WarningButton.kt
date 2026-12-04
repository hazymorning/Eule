package io.github.hazymorning.zuhause.design.settings

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.raised
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A full-width card that does something hard to undo, such as Sign out: its [text] in the primary ink, as the red marks
 * real problems only.
 */
@Composable
public fun WarningButton(text: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Zuhause.type.body,
        colour = Zuhause.colours.textPrimary,
        align = TextAlign.Center,
        modifier =
        modifier
            .fillMaxWidth()
            .tappable(onTap = onTap)
            .raised(RoundedCornerShape(concentric(Radii.card)))
            .padding(Spacing.inset),
    )
}
