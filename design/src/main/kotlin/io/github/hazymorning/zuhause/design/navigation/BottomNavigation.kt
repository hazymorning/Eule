package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The bottom navigation: the four [tabs] in the order and with the glyphs chosen in Settings, each its icon alone,
 * which TalkBack reads by the tab's name, on a face of its own that stands off the page by its tone
 * ([io.github.hazymorning.zuhause.design.theme.Colours.nav]), with no line along its top. The [selected] tab's icon is
 * in the accent, with a dot of it under the icon, which leaves the icon where it stands; the others are in the third
 * ink; no capsule, no line. It lies at the foot of the [Dock], which lifts it off what scrolls under it.
 */
@Composable
public fun BottomNavigation(
    tabs: List<ShownTab>,
    selected: String?,
    onSelect: (ShownTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colours = Zuhause.colours
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(colours.nav)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        tabs.forEach { tab ->
            key(tab.key) {
                val isSelected = tab.key == selected
                val tint by animateColorAsState(
                    if (isSelected) colours.accent else colours.textTertiary,
                    Motion.state(),
                    label = "tint",
                )
                val dot by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "dot")
                Box(
                    modifier =
                    Modifier
                        .weight(1f)
                        .height(Sizes.navigationTab)
                        .testTag(tab.tab.testTag + tab.room?.let { "_$it" }.orEmpty())
                        .selectable(
                            selected = isSelected,
                            interactionSource = null,
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(tab) }
                        .drawBehind { drawDot(colours.accent.copy(alpha = dot)) },
                    contentAlignment = Alignment.Center,
                ) {
                    GlyphIcon(
                        glyph = tab.glyph,
                        tint = tint,
                        size = Sizes.iconNavigation,
                        description = tabName(tab),
                    )
                }
            }
        }
    }
}

// The selected tab's dot, centred under the icon, [Spacing.s] below it.
private fun DrawScope.drawDot(colour: Color) {
    if (colour.alpha == 0f) return
    val radius = Sizes.navigationDot.toPx() / 2
    val below = Sizes.iconNavigation.toPx() / 2 + Spacing.s.toPx() + radius
    drawCircle(colour, radius = radius, center = Offset(center.x, center.y + below))
}
