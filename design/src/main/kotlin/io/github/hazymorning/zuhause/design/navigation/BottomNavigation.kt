package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The bottom navigation: four tabs, each its icon over its name, on a face of its own that stands off the canvas
 * (white in the light theme, the elevated grey in the dark one) above a hairline. The [selected] tab is told apart by
 * colour and weight alone: its icon in the accent, its name bold in ink; no capsule, no line.
 */
@Composable
public fun BottomNavigation(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    val lift =
        Shadow(
            radius = Spacing.l,
            color = colours.shadow.copy(alpha = if (colours.isDark) DARK_LIFT else LIGHT_LIFT),
            offset = DpOffset(x = 0.dp, y = -Spacing.xs),
        )
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .dropShadow(RectangleShape, lift)
            .background(colours.navigation)
            .hairline(colours.hairline, isTop = true)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.l, vertical = Spacing.xs),
    ) {
        Tab.entries.forEach { tab ->
            val isSelected = tab == selected
            val tint by animateColorAsState(
                if (isSelected) colours.accent else colours.inkTertiary,
                Motion.state(),
                label = "tint",
            )
            Column(
                modifier =
                Modifier
                    .weight(1f)
                    .height(Sizes.navigationTab)
                    .testTag(tab.testTag)
                    .selectable(
                        selected = isSelected,
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                    ) { onSelect(tab) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.xs, Alignment.CenterVertically),
            ) {
                GlyphIcon(glyph = tab.glyph, tint = tint, size = Sizes.iconNavigation)
                Text(
                    text = stringResource(tab.label),
                    style = if (isSelected) Zuhause.type.navigationChosen else Zuhause.type.navigation,
                    colour = if (isSelected) colours.ink else colours.inkTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

// The faint shadow the navigation casts up onto what scrolls under it.
private const val LIGHT_LIFT = 0.04f
private const val DARK_LIFT = 0.28f
