package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.Counts
import io.github.hazymorning.zuhause.design.card.Columns
import io.github.hazymorning.zuhause.design.card.LocalAcrossRow
import io.github.hazymorning.zuhause.design.card.columnsIn
import io.github.hazymorning.zuhause.design.control.FoldLink
import io.github.hazymorning.zuhause.design.edit.DragScroll
import io.github.hazymorning.zuhause.design.edit.HeadingGrip
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.layout.SectionForm
import kotlinx.coroutines.launch

/**
 * What a section holds, in its [form]: a grid inside the page's margins, as many to a row as the page's [columns] and
 * a wide one ([isWide]) across it, but fewer where a column would be narrower than [least] at the font scale, or one
 * row that runs to the screen's edges and scrolls sideways, every item [rowWidth] wide there and none across; as
 * icons, a grid of [Counts.iconColumns] to a row and none across, fewer only where a column would be narrower than
 * [Sizes.iconColumn], whose icons cast no shadow as they are moved and wear no grip in edit mode, as they have no card
 * to hold one: a long press picks one up. Either way the items move, settle and open their sheets as [edit] says. The
 * one form fades into the other. Outside edit mode a grid that holds more than [Counts.sectionCards] shows those alone
 * at first, and the rest of their row, the others a tap away. [item] draws an item for the form it lies in.
 */
@Composable
fun <K : Any> SectionCards(
    form: SectionForm,
    items: List<K>,
    columns: Columns,
    rowWidth: Dp,
    edit: GridEdit<K>,
    modifier: Modifier = Modifier,
    isWide: (K) -> Boolean = { false },
    least: Dp = Sizes.tileColumn,
    item: @Composable (key: K, form: SectionForm) -> Unit,
) {
    val shape = rounded(Radii.card)
    // An empty section shows where to put cards across the page, whatever its form.
    val shownForm = if (items.isEmpty()) SectionForm.Grid else form
    Crossfade(targetState = shownForm, animationSpec = Motion.fade(), modifier = modifier, label = "form") { shown ->
        when (shown) {
            SectionForm.Grid -> {
                val perRow = columnsIn(width = columns.width, fontScale = LocalDensity.current.fontScale, least = least)
                CutGrid(items = items, columns = perRow, isWide = isWide, edit = edit, shape = shape, least = least) {
                    // A card the grid lays out alone in its row lies across it, and ends as such a card does.
                    CompositionLocalProvider(LocalAcrossRow provides (perRow.perRow == 1 || isWide(it))) {
                        item(it, shown)
                    }
                }
            }

            SectionForm.Row -> {
                ReorderRow(items = items, itemWidth = rowWidth, edit = edit, shape = shape) { item(it, shown) }
            }

            SectionForm.Icons, SectionForm.Buttons -> {
                val most = Counts.iconColumns
                val fontScale = LocalDensity.current.fontScale
                val perRow =
                    columnsIn(width = columns.width, fontScale = fontScale, most = most, least = Sizes.iconColumn)
                CutGrid(
                    items = items,
                    columns = perRow,
                    isWide = { false },
                    edit = edit.copy(hasGrips = false),
                    shape = null,
                    least = Sizes.iconColumn,
                    most = most,
                ) { item(it, shown) }
            }
        }
    }
}

/**
 * Where a section of the page lies, as of its last layout: what a grid in it that folds back keeps in sight. A section
 * provides it to what it holds ([LocalSectionPlace]).
 */
internal class SectionPlace {
    var coordinates: LayoutCoordinates? = null

    /** Where the section begins in the window, its heading included; null while it is not laid out. */
    fun top(): Float? = coordinates?.takeIf { it.isAttached }?.positionInWindow()?.y
}

/** The section that holds what is drawn; null outside one. */
internal val LocalSectionPlace: ProvidableCompositionLocal<SectionPlace?> = staticCompositionLocalOf { null }

// A section's grid. Outside edit mode, while it holds more cards than a section shows at first, it shows those alone
// and under them a line that unfolds the rest, and then folds them back: the grid grows to them as they fade in, and
// shrinks back as they fade out, and the page under it follows. Edit mode unfolds it, to arrange every card, and
// folds it again after, unless the user had unfolded it; as the page's sections then come to their places at a
// stroke, the grid takes its new size at once with them, the rest fading in once there is room for them and out
// before it folds back, and the line comes and goes at its full height.
@Composable
private fun <K : Any> CutGrid(
    items: List<K>,
    columns: Columns,
    isWide: (K) -> Boolean,
    edit: GridEdit<K>,
    shape: Shape?,
    least: Dp,
    most: Int = Counts.gridColumns,
    item: @Composable (K) -> Unit,
) {
    val shown = shownWhenCut(order = items, isWide = isWide, columns = columns.perRow, least = Counts.sectionCards)
    val rest = items.size - shown
    var isUnfolded by rememberSaveable { mutableStateOf(false) }
    val unfolded = remember { Animatable(if (isUnfolded || edit.isEditing) 1f else 0f) }
    val revealed = remember { Animatable(1f) }
    val cut = remember(shown) { GridCut(shown = shown, unfolded = { unfolded.value }, revealed = { revealed.value }) }
    // The rest the line counts; as it fades away with none left, the last it counted.
    val counted = remember { mutableIntStateOf(rest) }
    if (rest > 0) counted.intValue = rest
    val scope = rememberCoroutineScope()
    val place = LocalSectionPlace.current
    val clear = with(LocalDensity.current) { Sizes.headFade.toPx() }
    LaunchedEffect(edit.isEditing) {
        val isWhole = edit.isEditing || isUnfolded
        if (isWhole == (unfolded.targetValue == 1f)) return@LaunchedEffect
        if (isWhole) {
            revealed.snapTo(0f)
            unfolded.snapTo(1f)
            revealed.animateTo(1f, Motion.fadeAfterMove())
        } else {
            revealed.animateTo(0f, Motion.fadeBeforeMove())
            unfolded.snapTo(0f)
            revealed.snapTo(1f)
        }
    }
    val isArranging = LocalArranging.current
    Column {
        ReorderGrid(
            items = items,
            isWide = isWide,
            edit = edit,
            shape = shape,
            modifier = Modifier.padding(horizontal = Spacing.page),
            cut = cut.takeIf { rest > 0 },
            least = least,
            most = most,
            item = item,
        )
        AnimatedVisibility(
            visible = rest > 0 && !edit.isEditing,
            enter =
            if (isArranging) fadeIn(Motion.fadeAfterMove()) else expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = if (isArranging) ExitTransition.None else shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            FoldLink(
                text =
                if (isUnfolded) {
                    stringResource(R.string.section_fewer)
                } else {
                    pluralStringResource(R.plurals.section_more, counted.intValue, counted.intValue)
                },
                onTap = {
                    isUnfolded = !isUnfolded
                    scope.launch {
                        if (isUnfolded) {
                            unfolded.animateTo(1f, Motion.move())
                        } else {
                            unfolded.foldBack(scroll = edit.scroll, top = place?.top(), clear = clear)
                        }
                    }
                },
            )
        }
    }
}

// Folds a grid back, the page ([scroll]) scrolling back as it goes as far as the section's top ([top], in the window)
// lies above where the page shows its items in the clear, [clear] below the page's head: the section comes to rest
// in sight, its heading too, wherever it had been scrolled to.
private suspend fun Animatable<Float, AnimationVector1D>.foldBack(scroll: DragScroll?, top: Float?, clear: Float) {
    val back = if (scroll != null && top != null) (scroll.shownTop + clear - top).coerceAtLeast(0f) else 0f
    val from = value
    var last = from
    animateTo(0f, Motion.move()) {
        if (scroll != null && back > 0f && from > 0f) scroll.list.dispatchRawDelta(-back * (last - value) / from)
        last = value
    }
}

/**
 * What a section's heading holds last in edit mode ([isEditing]): the grip by which the section is moved; nothing
 * outside it.
 */
fun sectionGrip(isEditing: Boolean): (@Composable () -> Unit)? = if (isEditing) ({ HeadingGrip() }) else null
