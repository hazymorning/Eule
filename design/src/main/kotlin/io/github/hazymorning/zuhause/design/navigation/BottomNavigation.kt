package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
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
import androidx.compose.runtime.key
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The bottom navigation: the four [tabs] in the order and with the glyphs chosen in Settings, each its icon alone,
 * which TalkBack reads by the tab's name, on a face of its own that stands off the canvas (white in the light theme,
 * the elevated grey in the dark one) below a hairline. The [selected] tab is told apart by colour alone: its icon in
 * the accent, the others in the third ink; no capsule, no line. It lies at the foot of the [Dock], which lifts it off
 * what scrolls under it.
 */
@Composable
public fun BottomNavigation(
    tabs: List<ShownTab>,
    selected: Tab,
    onSelect: (Tab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.navigation)
            .hairline(colours.hairline, isTop = true)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        tabs.forEach { (tab, glyph) ->
            key(tab) {
                val isSelected = tab == selected
                val tint by animateColorAsState(
                    if (isSelected) colours.accent else colours.inkTertiary,
                    Motion.state(),
                    label = "tint",
                )
                Box(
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
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(
                        glyph = glyph,
                        tint = tint,
                        size = Sizes.iconNavigation,
                        description = tabName(tab),
                    )
                }
            }
        }
    }
}
