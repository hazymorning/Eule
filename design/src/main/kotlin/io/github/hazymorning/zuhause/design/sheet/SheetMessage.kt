package io.github.hazymorning.zuhause.design.sheet

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.endingOnWords

/**
 * What a sheet says in a sentence or two of its own, such as why a device cannot be reached or what a question means:
 * one paragraph in the body's quiet ink, on the sheet's content line as every word in a sheet is ([Zuhause.indent]),
 * never in its middle, and ending on its last baseline, so that what lies under it is measured from its letters.
 */
@Composable
public fun SheetMessage(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = Zuhause.type.body,
        colour = Zuhause.colours.textSecondary,
        modifier = modifier.padding(horizontal = Zuhause.indent).endingOnWords(),
    )
}
