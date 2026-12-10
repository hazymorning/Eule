package io.github.hazymorning.zuhause.design.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/** A quiet line under a group ([SettingsGroup]), such as how many more match. */
@Composable
public fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(text = text, style = Zuhause.type.label, colour = Zuhause.colours.textSecondary, modifier = modifier)
}
