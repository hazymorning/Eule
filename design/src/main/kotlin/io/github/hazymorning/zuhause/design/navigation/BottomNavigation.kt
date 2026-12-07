package io.github.hazymorning.zuhause.design.navigation

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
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
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.edit.LocalRemoveTarget
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.icon.glyphInk
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.lifted
import io.github.hazymorning.zuhause.design.theme.tappable
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** What a tab of the bottom navigation shows in its icon's top end corner while something in its place is on. */
public sealed interface TabBadge {
    /** Something is on there, such as music that plays: a small dot. */
    public data object Dot : TabBadge

    /** How many are on there, such as lights: [count] in a disc a little larger than the dot. */
    public data class Count(public val count: Int) : TabBadge
}

/**
 * What the bottom navigation does while edit mode arranges it in place: a tab dragged sideways and let go is moved
 * ([onMove], by its key and the keys of the tabs it now lies between), a tab set down on the edit bar above is taken
 * out ([onRemove], by its key; Home stays), and the plus after the tabs opens the places to choose from ([onAdd]).
 */
@Immutable
public class NavigationEdit(
    public val onMove: (key: String, before: String?, after: String?) -> Unit,
    public val onRemove: (key: String) -> Unit,
    public val onAdd: () -> Unit,
)

/**
 * The bottom navigation: the [tabs] in the order and with the glyphs chosen for them, then Settings itself, always
 * last ([settingsTab]). Each is its icon alone, which TalkBack reads by the tab's name, on a face of its own that stands
 * off the page by its tone ([io.github.hazymorning.zuhause.design.theme.Colours.nav]), with no line along its top. The
 * [selected] tab's icon is drawn in the primary ink, the others in the third: the open tab is only the stronger one,
 * with no shape behind it. While something is on in a tab's place, its badge ([badges], by the tab's key) sits in the
 * top end corner of its icon's box, at one place on every tab whatever its glyph draws, with a gap of the bar's tone
 * around it where it meets the icon: a dot of the accent, or how many in a disc a little larger, on the dot's line.
 * It lies at the foot of the [Dock], which lifts it off what scrolls under it.
 *
 * In edit mode ([edit]) the bar is arranged where it lies: each tab stands on a tile, as something to take hold of,
 * and follows a finger that drags it, sideways among the others, which make room, or up onto the edit bar, where
 * letting go takes it out of the menu; a tap leads to its place as always; and a plus on a tile of its own after the
 * last tab opens the places to choose from. Settings keeps its place and its look, as it is none of the tabs to
 * arrange, and the badges rest.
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
            .padding(horizontal = Spacing.page, vertical = Sizes.navigationInset),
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
            ArrangedTabs(
                tabs = tabs,
                selected = selected,
                onSelect = onSelect,
                edit = edit,
                modifier = Modifier.weight(tabs.size + 1f),
            )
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

// One tab: its icon, in the primary ink while selected, and its badge in the icon's top end corner while it has one.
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
            ink = glyphInk(tab.glyph, Sizes.iconNavigation),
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

// The tabs as edit mode arranges them, each in a slot as wide as the others', and the plus in a slot after them. A tab
// under a finger follows it; as it passes the middle of a neighbour, that one moves into the slot it left, and where
// the finger lets go the tab settles into its slot and is moved for good, or, let go on the edit bar, is taken out.
// The tiles are a tab's size, or as much smaller as their slots are narrow.
@Composable
private fun ArrangedTabs(
    tabs: List<ShownTab>,
    selected: String?,
    onSelect: (ShownTab) -> Unit,
    edit: NavigationEdit,
    modifier: Modifier,
) {
    // The keys in the order they show, which a drag changes before the drop does for good.
    var order by remember(tabs) { mutableStateOf(tabs.map { it.key }) }
    val way = if (LocalLayoutDirection.current == LayoutDirection.Rtl) -1f else 1f
    val haptics = rememberHaptics()
    BoxWithConstraints(modifier = modifier.height(Sizes.navigationTab)) {
        val slot = maxWidth / (tabs.size + 1)
        val tile = minOf(Sizes.navigationTab, slot - Spacing.item)
        val slotPx = with(LocalDensity.current) { slot.toPx() }
        tabs.forEach { tab ->
            key(tab.key) {
                ArrangedTab(
                    tab = tab,
                    isSelected = tab.key == selected,
                    place = TabPlace(at = order.indexOf(tab.key), of = order.size, slot = slot, tile = tile, way = way),
                    onSelect = { onSelect(tab) },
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
                    onRemove = { edit.onRemove(tab.key) }.takeIf { tab.tab != Tab.Home },
                )
            }
        }
        Box(
            modifier =
            Modifier
                .width(slot)
                .height(Sizes.navigationTab)
                .graphicsLayer { translationX = way * tabs.size * slotPx }
                .tappable(onTap = edit.onAdd, label = stringResource(R.string.navigation_add)),
            contentAlignment = Alignment.Center,
        ) {
            TabTile(size = tile, isLifted = false) {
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

// Where a tab stands in the row edit mode arranges: the [at]th of [of], in a slot [slot] wide, on a tile [tile]
// wide, the row running in the reading direction ([way], 1 from the left and -1 from the right).
private class TabPlace(val at: Int, val of: Int, val slot: Dp, val tile: Dp, val way: Float)

// A tab in its slot. It slides to its slot as the order changes, and under a finger it goes where the finger goes:
// along the row, telling the row each slot it passes into ([onPass]), and up out of it towards the edit bar, which
// offers to take it ([onRemove], null for a tab that stays). Where the finger lets go it is taken out, on the bar, or
// set down ([onDrop]). A tap leads to its place ([onSelect]); TalkBack moves and removes it by its actions instead.
@Suppress("LongMethod") // One tab's touches, its place while held and its actions, which belong together.
@Composable
private fun ArrangedTab(
    tab: ShownTab,
    isSelected: Boolean,
    place: TabPlace,
    onSelect: () -> Unit,
    onPass: (to: Int) -> Unit,
    onDrop: () -> Unit,
    onRemove: (() -> Unit)?,
) {
    val slotPx = with(LocalDensity.current) { place.slot.toPx() }
    val rest = place.at * slotPx
    val position = remember { Animatable(rest) }
    val rise = remember { Animatable(0f) }
    var held by remember { mutableStateOf<Offset?>(null) }
    var coordinates by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val scope = rememberCoroutineScope()
    val target = LocalRemoveTarget.current
    val at by rememberUpdatedState(place.at)
    val pass by rememberUpdatedState(onPass)
    val drop by rememberUpdatedState(onDrop)
    val remove by rememberUpdatedState(onRemove)
    LaunchedEffect(rest) { position.animateTo(rest, Motion.move()) }
    val letGo = { isSetDown: Boolean ->
        val from = held
        held = null
        val taken = remove.takeIf { target.end() && isSetDown }
        if (taken != null) {
            taken()
        } else {
            drop()
            if (from != null) {
                scope.launch {
                    position.snapTo(from.x)
                    position.animateTo(at * slotPx, Motion.move())
                }
                scope.launch {
                    rise.snapTo(from.y)
                    rise.animateTo(0f, Motion.move())
                }
            }
        }
    }
    val moves =
        listOfNotNull(
            CustomAccessibilityAction(stringResource(R.string.navigation_move_earlier)) {
                pass(at - 1)
                drop()
                true
            }.takeIf { place.at > 0 },
            CustomAccessibilityAction(stringResource(R.string.navigation_move_later)) {
                pass(at + 1)
                drop()
                true
            }.takeIf { place.at < place.of - 1 },
            onRemove?.let { taken ->
                CustomAccessibilityAction(stringResource(R.string.navigation_remove)) {
                    taken()
                    true
                }
            },
        )
    Box(
        modifier =
        Modifier
            .width(place.slot)
            .height(Sizes.navigationTab)
            .zIndex(if (held != null) 1f else 0f)
            .graphicsLayer {
                translationX = place.way * (held?.x ?: position.value)
                translationY = held?.y ?: rise.value
            }
            .onGloballyPositioned { coordinates = it }
            .testTag(tab.tab.testTag + tab.room?.let { "_$it" }.orEmpty())
            .pointerInput(slotPx, place.of, place.way) {
                detectDragGestures(
                    onDragStart = {
                        held = Offset(x = at * slotPx, y = 0f)
                        if (remove != null) target.offer()
                    },
                    onDragEnd = { letGo(true) },
                    onDragCancel = { letGo(false) },
                ) { change, amount ->
                    change.consume()
                    val from = held ?: Offset.Zero
                    // Along the row within it, and up out of it only, towards the bar that takes a tab out.
                    val to =
                        Offset(
                            x = (from.x + place.way * amount.x).coerceIn(0f, (place.of - 1) * slotPx),
                            y = (from.y + amount.y).coerceAtMost(0f),
                        )
                    held = to
                    coordinates?.takeIf { it.isAttached }?.let { target.moveTo(it.localToWindow(change.position)) }
                    val over = ((to.x + slotPx / 2) / slotPx).toInt().coerceIn(0, place.of - 1)
                    if (over != at) pass(over)
                }
            }
            .selectable(
                selected = isSelected,
                interactionSource = null,
                indication = null,
                role = Role.Tab,
                onClick = onSelect,
            )
            .semantics { customActions = moves },
        contentAlignment = Alignment.Center,
    ) {
        TabTile(size = place.tile, isLifted = held != null) {
            TabIcon(tab = tab, isSelected = isSelected, description = tabName(tab))
        }
    }
}

// The tile a tab stands on while the bar is arranged, [size] wide: a control's face on the bar, lifted while a finger
// holds it.
@Composable
private fun TabTile(size: Dp, isLifted: Boolean, content: @Composable () -> Unit) {
    val shape = RoundedCornerShape(Radii.key)
    Box(
        modifier =
        Modifier
            .size(size)
            .lifted(isLifted = isLifted, shape = shape)
            .background(Zuhause.colours.controlOnSurface, shape),
        contentAlignment = Alignment.Center,
    ) { content() }
}

// The icon, and its badge in the top end corner of what its glyph draws ([ink]), as Music's dot ends its note's stem: a
// dot has its middle a dot's radius under the box's top and inside its end, but never past the ink, so that on a narrow
// glyph, the remote's, it moves in to the ink's end, on a low one down to its top, and covers the glyph's corner as it
// covers the stem's end. A count has its middle on the dot's line and begins where the dot begins, so that it covers
// the corner a little and grows towards the end, a longer one further. The glyph is drawn the same way round in both
// directions, so right to left its end is the ink's left edge. A badge takes no room: an icon stands where it does
// without one.
@Composable
private fun Badged(ink: DpRect, icon: @Composable () -> Unit, badge: @Composable () -> Unit) {
    Layout(contents = listOf(icon, badge)) { (icons, badges), constraints ->
        val glyph = icons.map { it.measure(constraints) }
        val marks = badges.map { it.measure(Constraints()) }
        val width = glyph.maxOfOrNull { it.width } ?: 0
        val height = glyph.maxOfOrNull { it.height } ?: 0
        val radius = Sizes.badgeDot.toPx() / 2
        // A badge is measured with the gap around it.
        val gap = Sizes.badgeGap.toPx()
        val line = maxOf(radius, ink.top.toPx())
        val isLtr = layoutDirection == LayoutDirection.Ltr
        val middle = if (isLtr) minOf(width - radius, ink.right.toPx()) else maxOf(radius, ink.left.toPx())
        layout(width, height) {
            glyph.forEach { it.place(x = 0, y = 0) }
            marks.forEach { mark ->
                val start = if (isLtr) middle - radius - gap else middle + radius + gap - mark.width
                mark.place(x = start.roundToInt(), y = (line - mark.height / 2f).roundToInt())
            }
        }
    }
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
                        .padding(horizontal = Sizes.badgeCountSide),
                    contentAlignment = Alignment.Center,
                ) {
                    CompositionLocalProvider(LocalDensity provides capped) {
                        Text(text = badge.count.toString(), style = Zuhause.type.small, colour = colours.onAccent)
                    }
                }
        }
    }
}

// How far a count's figures grow with the phone's font scale.
private const val MOST_FONT_SCALE = 1.3f
