package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.hairline

/**
 * The icon-only bottom navigation, 73 dp above the system's navigation bar: five tabs, the
 * [selected] one in a soft accent capsule. TalkBack reads each tab's name.
 */
@Composable
public fun BottomNavigation(selected: Tab, onSelect: (Tab) -> Unit, modifier: Modifier = Modifier) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.bar)
            .hairline(colours.divider, isTop = true)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(
                start = Spacing.barHorizontal,
                end = Spacing.barHorizontal,
                top = Spacing.barTop + Sizes.hairline,
                bottom = Spacing.barBottom,
            ),
        horizontalArrangement = Arrangement.spacedBy(Spacing.barTabs),
    ) {
        Tab.entries.forEach { tab ->
            val isSelected = tab == selected
            val capsule by animateFloatAsState(if (isSelected) 1f else 0f, Motion.press(), label = "capsule")
            val tint by animateColorAsState(
                if (isSelected) colours.accent else colours.inkMuted,
                Motion.state(),
                label = "tint",
            )
            val label = stringResource(tab.label)
            Box(
                modifier =
                Modifier
                    .weight(1f)
                    .height(Sizes.barTab)
                    .testTag(tab.testTag)
                    .semantics { contentDescription = label }
                    .selectable(
                        selected = isSelected,
                        interactionSource = null,
                        indication = null,
                        role = Role.Tab,
                    ) { onSelect(tab) },
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    modifier =
                    Modifier
                        .size(width = Sizes.barCapsuleWidth, height = Sizes.barCapsuleHeight)
                        .graphicsLayer(alpha = capsule, scaleX = CAPSULE_FROM + (1 - CAPSULE_FROM) * capsule)
                        .background(colours.accentSoft, RoundedCornerShape(Radii.chip)),
                )
                GlyphIcon(glyph = tab.glyph, tint = tint, size = Sizes.iconNavigation)
            }
        }
    }
}

// The capsule grows out of the icon's width as its tab is chosen.
private const val CAPSULE_FROM = 0.6f
