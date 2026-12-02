package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/** A section's title, flush left, with an optional text [action] at the right: "All rooms", "All off". */
@Composable
public fun SectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    isActionMuted: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
    ) {
        Text(
            text = title,
            style = Zuhause.type.section,
            colour = Zuhause.colours.inkMuted,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        if (action != null) TextLink(text = action, onTap = onAction, isMuted = isActionMuted)
    }
}
