package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.glyphVector
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** What a tab of the bottom navigation shows at its icon's top end while something in its place is on. */
public sealed interface TabBadge {
    /** Something is on there, such as music that plays: a small dot. */
    public data object Dot : TabBadge

    /** How many are on there, such as lights: [count] in a disc a little larger than the dot. */
    public data class Count(public val count: Int) : TabBadge
}

/**
 * The bottom navigation: the [tabs] in the order and with the glyphs chosen in Settings, then Settings itself, always
 * last ([settingsTab]). Each is its icon alone, which TalkBack reads by the tab's name, on a face of its own that stands
 * off the page by its tone ([io.github.hazymorning.zuhause.design.theme.Colours.nav]), with no line along its top. The
 * [selected] tab's icon lies on a disc of the accent, in the ink on it, as a round button that is on; the others are in
 * the third ink. While something is on in a tab's place, its badge ([badges], by the tab's key) sits at the top end of
 * its icon, with a gap of the bar's tone around it where it meets the icon: a dot of the accent, or how many in a disc a
 * little larger. The selected tab shows its place itself, so its badge gives way to the disc. It lies at the foot of
 * the [Dock], which lifts it off what scrolls under it.
 */
@Composable
public fun BottomNavigation(
    tabs: List<ShownTab>,
    selected: String?,
    onSelect: (ShownTab) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<String, TabBadge> = emptyMap(),
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(Zuhause.colours.nav)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.l, vertical = Spacing.m),
    ) {
        (tabs + settingsTab).forEach { tab ->
            key(tab.key) {
                NavigationTab(
                    tab = tab,
                    isSelected = tab.key == selected,
                    badge = badges[tab.key],
                    onSelect = { onSelect(tab) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
    }
}

// One tab: its icon, on the accent's disc while selected, and its badge at the icon's top end while it has one.
@Composable
private fun NavigationTab(
    tab: ShownTab,
    isSelected: Boolean,
    badge: TabBadge?,
    onSelect: () -> Unit,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    val tint by animateColorAsState(
        if (isSelected) colours.onAccent else colours.textTertiary,
        Motion.state(),
        label = "tint",
    )
    val disc by animateFloatAsState(if (isSelected) 1f else 0f, Motion.state(), label = "disc")
    val name = tabName(tab)
    val description =
        when (badge) {
            is TabBadge.Count -> stringResource(R.string.navigation_badge_count, name, badge.count)
            TabBadge.Dot -> stringResource(R.string.navigation_badge_dot, name)
            null -> name
        }
    // The last badge stays while it fades out, after what it told has gone.
    val last = remember { arrayOfNulls<TabBadge>(1) }
    if (badge != null) last[0] = badge
    Box(
        modifier =
        modifier
            .height(Sizes.navigationTab)
            .testTag(tab.tab.testTag + tab.room?.let { "_$it" }.orEmpty())
            .selectable(
                selected = isSelected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onSelect,
            )
            .drawBehind {
                if (disc > 0f) {
                    drawCircle(colours.accent.copy(alpha = disc), radius = Sizes.navigationDisc.toPx() / 2)
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Badged(
            corner = inkCorner(tab.glyph),
            icon = { GlyphIcon(glyph = tab.glyph, tint = tint, size = Sizes.iconNavigation, description = description) },
            badge = {
                AnimatedVisibility(
                    visible = badge != null && !isSelected,
                    enter = fadeIn(Motion.fade()),
                    exit = fadeOut(Motion.fade()),
                ) {
                    last[0]?.let { shown -> Badge(shown) }
                }
            },
        )
    }
}

// The icon, and its badge on [corner], the top end corner of the icon's drawing as a share of its size: a dot has its
// middle there, wherever in its grid the glyph draws; a count reaches as far into the glyph as the dot does, and grows
// away from it, up and to the end.
@Composable
private fun Badged(corner: Offset, icon: @Composable () -> Unit, badge: @Composable () -> Unit) {
    Layout(contents = listOf(icon, badge)) { (icons, badges), constraints ->
        val glyph = icons.map { it.measure(constraints) }
        val marks = badges.map { it.measure(Constraints()) }
        val width = glyph.maxOfOrNull { it.width } ?: 0
        val height = glyph.maxOfOrNull { it.height } ?: 0
        val dot = (Sizes.badgeDot / 2 + Sizes.badgeGap).toPx()
        layout(width, height) {
            glyph.forEach { it.place(x = 0, y = 0) }
            marks.forEach { mark ->
                // The middle of the badge's round end towards the glyph, as far along the diagonal as it is larger.
                val round = mark.height / 2f
                val away = (round - dot).coerceAtLeast(0f) / SQRT_2
                val x = corner.x * width + away - round
                val y = corner.y * height - away - round
                mark.place(x = x.roundToInt(), y = y.roundToInt())
            }
        }
    }
}

// The top end corner of [glyph]'s drawing, as a share of its size from its top start: how far its strokes reach to the
// end and how high, as its vector draws them, whatever room its grid leaves around them.
@Composable
private fun inkCorner(glyph: Glyph): Offset {
    val vector = glyphVector(glyph, Sizes.iconNavigation)
    return remember(vector) { vector.inkCorner() }
}

// The vector's paths' reach, each widened by half its stroke; the glyphs draw without groups that move their paths.
private fun ImageVector.inkCorner(): Offset {
    var end = 0f
    var top = viewportHeight
    fun reach(group: VectorGroup) {
        group.forEach { node ->
            when (node) {
                is VectorGroup -> reach(node)
                is VectorPath -> {
                    val half = if (node.stroke != null) node.strokeLineWidth / 2 else 0f
                    val bounds = node.pathData.toPath().getBounds()
                    end = maxOf(end, bounds.right + half)
                    top = minOf(top, bounds.top - half)
                }
            }
        }
    }
    reach(root)
    return if (end > top) Offset(end / viewportWidth, top / viewportHeight) else Offset(1f, 0f)
}

// A badge on the bar's tone, which keeps a gap of it around the badge where it meets the icon. A count's figures grow
// with the font only up to [MOST_FONT_SCALE], so that it stays a badge on the icon rather than covering it.
@Composable
private fun Badge(badge: TabBadge) {
    val colours = Zuhause.colours
    val density = LocalDensity.current
    val capped = Density(density.density, fontScale = minOf(density.fontScale, MOST_FONT_SCALE))
    Box(Modifier.background(colours.nav, CircleShape).padding(Sizes.badgeGap)) {
        when (badge) {
            TabBadge.Dot -> Box(Modifier.size(Sizes.badgeDot).background(colours.accent, CircleShape))
            is TabBadge.Count ->
                Box(
                    modifier =
                    Modifier
                        .heightIn(min = Sizes.badgeCount)
                        .widthIn(min = Sizes.badgeCount)
                        .background(colours.accent, CircleShape)
                        .padding(horizontal = COUNT_SIDE),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalDensity provides capped) {
                        Text(text = badge.count.toString(), style = Zuhause.type.small, colour = colours.onAccent)
                    }
                }
        }
    }
}

// The room beside a count's figures, where two of them make the disc a capsule.
private val COUNT_SIDE = 4.dp

private val SQRT_2 = sqrt(2f)

// How far a count's figures grow with the phone's font scale.
private const val MOST_FONT_SCALE = 1.3f
