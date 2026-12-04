package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.edit.lifted
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.glyphVector
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlinx.coroutines.launch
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
 * What the bottom navigation does while edit mode arranges it in place: a tap on a tab opens its sheet ([onOpen]), a
 * tab dragged sideways and let go is moved ([onMove], by its key and the keys of the tabs it now lies between), and the
 * plus after the tabs adds a place ([onAdd], null once the tabs are full).
 */
@Immutable
public class NavigationEdit(
    public val onOpen: (ShownTab) -> Unit,
    public val onMove: (key: String, before: String?, after: String?) -> Unit,
    public val onAdd: (() -> Unit)?,
)

/**
 * The bottom navigation: the [tabs] in the order and with the glyphs chosen for them, then Settings itself, always
 * last ([settingsTab]). Each is its icon alone, which TalkBack reads by the tab's name, on a face of its own that stands
 * off the page by its tone ([io.github.hazymorning.zuhause.design.theme.Colours.nav]), with no line along its top. The
 * [selected] tab's icon is drawn in the primary ink, the others in the third: the open tab is only the stronger one,
 * with no shape behind it. While something is on in a tab's place, its badge ([badges], by the tab's key) sits at the
 * top end of its icon, with a gap of the bar's tone around it where it meets the icon: a dot of the accent, or how many
 * in a disc a little larger. It lies at the foot of the [Dock], which lifts it off what scrolls under it.
 *
 * In edit mode ([edit]) the bar is arranged where it lies: each tab stands on a tile, as something to take hold of,
 * and follows a finger that drags it sideways, the others making room; a tap opens its sheet; and a plus on a tile of
 * its own after the last tab adds a place while there is room. Settings keeps its place and its look, as it is none of
 * the tabs to arrange, and the badges rest.
 */
@Composable
public fun BottomNavigation(
    tabs: List<ShownTab>,
    selected: String?,
    onSelect: (ShownTab) -> Unit,
    modifier: Modifier = Modifier,
    badges: Map<String, TabBadge> = emptyMap(),
    edit: NavigationEdit? = null,
) {
    Row(
        modifier =
        modifier
            .fillMaxWidth()
            .background(Zuhause.colours.nav)
            .selectableGroup()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = Spacing.l, vertical = Sizes.navigationInset),
    ) {
        if (edit == null) {
            tabs.forEach { tab ->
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
        } else {
            val slots = tabs.size + if (edit.onAdd != null) 1 else 0
            ArrangedTabs(tabs = tabs, selected = selected, edit = edit, modifier = Modifier.weight(slots.toFloat()))
        }
        NavigationTab(
            tab = settingsTab,
            isSelected = settingsTab.key == selected,
            badge = null,
            onSelect = { onSelect(settingsTab) },
            modifier = Modifier.weight(1f),
        )
    }
}

// One tab: its icon, in the primary ink while selected, and its badge at the icon's top end while it has one.
@Composable
private fun NavigationTab(
    tab: ShownTab,
    isSelected: Boolean,
    badge: TabBadge?,
    onSelect: () -> Unit,
    modifier: Modifier,
) {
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
            ),
        contentAlignment = Alignment.Center,
    ) {
        Badged(
            corner = inkCorner(tab.glyph),
            icon = { TabIcon(tab = tab, isSelected = isSelected, description = description) },
            badge = {
                AnimatedVisibility(visible = badge != null, enter = fadeIn(Motion.fade()), exit = fadeOut(Motion.fade())) {
                    last[0]?.let { shown -> Badge(shown) }
                }
            },
        )
    }
}

// A tab's icon: the primary ink while its tab is the open one, the third ink otherwise.
@Composable
private fun TabIcon(tab: ShownTab, isSelected: Boolean, description: String?) {
    val colours = Zuhause.colours
    val tint by animateColorAsState(
        if (isSelected) colours.textPrimary else colours.textTertiary,
        Motion.state(),
        label = "tint",
    )
    GlyphIcon(glyph = tab.glyph, tint = tint, size = Sizes.iconNavigation, description = description)
}

// The tabs as edit mode arranges them, each in a slot as wide as the others', and the plus in a slot after them while
// there is room. A tab under a finger follows it along the row; as it passes the middle of a neighbour, that one moves
// into the slot it left, and where the finger lets go the tab settles into its slot and is moved for good.
@Composable
private fun ArrangedTabs(tabs: List<ShownTab>, selected: String?, edit: NavigationEdit, modifier: Modifier) {
    // The keys in the order they show, which a drag changes before the drop does for good.
    var order by remember(tabs) { mutableStateOf(tabs.map { it.key }) }
    val slots = tabs.size + if (edit.onAdd != null) 1 else 0
    val way = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val haptics = rememberHaptics()
    BoxWithConstraints(modifier = modifier.height(Sizes.navigationTab)) {
        val slot = maxWidth / slots
        val slotPx = with(LocalDensity.current) { slot.toPx() }
        tabs.forEach { tab ->
            key(tab.key) {
                ArrangedTab(
                    tab = tab,
                    isSelected = tab.key == selected,
                    place = order.indexOf(tab.key),
                    places = order.size,
                    slot = slot,
                    way = way,
                    onOpen = { edit.onOpen(tab) },
                    onPass = { to ->
                        order = order.toMutableList().apply { add(to, removeAt(indexOf(tab.key))) }
                        haptics.tick()
                    },
                    onDrop = {
                        val at = order.indexOf(tab.key)
                        if (order != tabs.map { it.key }) {
                            edit.onMove(tab.key, order.getOrNull(at + 1), order.getOrNull(at - 1))
                        }
                    },
                )
            }
        }
        edit.onAdd?.let { add ->
            Box(
                modifier =
                Modifier
                    .width(slot)
                    .height(Sizes.navigationTab)
                    .graphicsLayer { translationX = way * tabs.size * slotPx }
                    .tappable(onTap = add, label = stringResource(R.string.navigation_add)),
                contentAlignment = Alignment.Center,
            ) {
                TabTile(isLifted = false) {
                    GlyphIcon(
                        glyph = Glyph.Plus,
                        tint = Zuhause.colours.textSecondary,
                        size = Sizes.iconNavigation,
                        description = stringResource(R.string.navigation_add),
                    )
                }
            }
        }
    }
}

// A tab in its slot, the [place]th of [places], [slot] wide. It slides to its slot as the order changes, and under a
// finger it goes where the finger goes within the row, telling the row each slot it passes into ([onPass]) and where
// it was let go ([onDrop]). TalkBack moves it by its actions instead.
@Suppress("LongParameterList") // A tab's place in the row and what the row does with it, one parameter each.
@Composable
private fun ArrangedTab(
    tab: ShownTab,
    isSelected: Boolean,
    place: Int,
    places: Int,
    slot: Dp,
    way: Float,
    onOpen: () -> Unit,
    onPass: (to: Int) -> Unit,
    onDrop: () -> Unit,
) {
    val slotPx = with(LocalDensity.current) { slot.toPx() }
    val rest = place * slotPx
    val position = remember { Animatable(rest) }
    var held by remember { mutableStateOf<Float?>(null) }
    val scope = rememberCoroutineScope()
    val at by rememberUpdatedState(place)
    val pass by rememberUpdatedState(onPass)
    val drop by rememberUpdatedState(onDrop)
    LaunchedEffect(rest) { position.animateTo(rest, Motion.reorder()) }
    val letGo = {
        val from = held
        held = null
        drop()
        if (from != null) {
            scope.launch {
                position.snapTo(from)
                position.animateTo(at * slotPx, Motion.reorder())
            }
        }
    }
    val earlier = stringResource(R.string.navigation_move_earlier)
    val later = stringResource(R.string.navigation_move_later)
    val moves =
        listOfNotNull(
            CustomAccessibilityAction(earlier) {
                pass(at - 1)
                drop()
                true
            }.takeIf { place > 0 },
            CustomAccessibilityAction(later) {
                pass(at + 1)
                drop()
                true
            }.takeIf { place < places - 1 },
        )
    Box(
        modifier =
        Modifier
            .width(slot)
            .height(Sizes.navigationTab)
            .zIndex(if (held != null) 1f else 0f)
            .graphicsLayer { translationX = way * (held ?: position.value) }
            .testTag(tab.tab.testTag + tab.room?.let { "_$it" }.orEmpty())
            .pointerInput(slotPx, places, way) {
                detectHorizontalDragGestures(
                    onDragStart = { held = at * slotPx },
                    onDragEnd = letGo,
                    onDragCancel = letGo,
                ) { change, amount ->
                    change.consume()
                    val to = ((held ?: 0f) + way * amount).coerceIn(0f, (places - 1) * slotPx)
                    held = to
                    val over = ((to + slotPx / 2) / slotPx).toInt().coerceIn(0, places - 1)
                    if (over != at) pass(over)
                }
            }
            .tappable(onTap = onOpen, label = stringResource(R.string.navigation_change))
            .semantics { customActions = moves },
        contentAlignment = Alignment.Center,
    ) {
        TabTile(isLifted = held != null) { TabIcon(tab = tab, isSelected = isSelected, description = tabName(tab)) }
    }
}

// The tile a tab stands on while the bar is arranged: a control's face on the bar, lifted while a finger holds it.
@Composable
private fun TabTile(isLifted: Boolean, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Radii.key)
    Box(
        modifier =
        Modifier
            .size(Sizes.navigationTab)
            .lifted(isLifted = isLifted, shape = shape)
            .background(Zuhause.colours.controlOnSurface, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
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
