package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.edit.HeadingGrip
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.layout.SectionForm

/**
 * What a section holds, in its [form]: a grid inside the page's margins, two to a row and a wide one ([isWide]) across
 * it, or one row that runs to the screen's edges and scrolls sideways, every item [rowWidth] wide there and none
 * across. Either way the items move, settle and open their sheets as [edit] says. The one form fades into the other.
 * [item] draws an item for the form it lies in.
 */
@Composable
fun <K : Any> SectionCards(
    form: SectionForm,
    items: List<K>,
    rowWidth: Dp,
    edit: GridEdit<K>,
    modifier: Modifier = Modifier,
    isWide: (K) -> Boolean = { false },
    item: @Composable (key: K, form: SectionForm) -> Unit,
) {
    val shape = RoundedCornerShape(Radii.card)
    // An empty section shows where to put cards across the page, whatever its form.
    val shownForm = if (items.isEmpty()) SectionForm.Grid else form
    Crossfade(targetState = shownForm, animationSpec = Motion.fade(), modifier = modifier, label = "form") { shown ->
        when (shown) {
            SectionForm.Grid -> {
                ReorderGrid(
                    items = items,
                    isWide = isWide,
                    edit = edit,
                    shape = shape,
                    modifier = Modifier.padding(horizontal = Spacing.page),
                ) { item(it, shown) }
            }

            SectionForm.Row -> {
                ReorderRow(items = items, itemWidth = rowWidth, edit = edit, shape = shape) { item(it, shown) }
            }
        }
    }
}

/**
 * What a section's heading holds last in edit mode ([isEditing]): the grip by which the section is moved; nothing
 * outside it.
 */
fun sectionGrip(isEditing: Boolean): (@Composable () -> Unit)? = if (isEditing) ({ HeadingGrip() }) else null
