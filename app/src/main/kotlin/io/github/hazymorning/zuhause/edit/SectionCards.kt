package io.github.hazymorning.zuhause.edit

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.GlyphTab
import io.github.hazymorning.zuhause.design.control.GlyphTabs
import io.github.hazymorning.zuhause.design.icon.Glyph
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
    Crossfade(targetState = form, animationSpec = Motion.fade(), modifier = modifier, label = "form") { shown ->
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
 * What a section's heading holds last: in edit mode ([isEditing]) the choice of its [form], a grid or a row, each by
 * its glyph and the one the section has in the accent; nothing outside it.
 */
@Composable
fun formChoice(isEditing: Boolean, form: SectionForm, onForm: (SectionForm) -> Unit): (@Composable () -> Unit)? {
    if (!isEditing) return null
    val forms = SectionForm.entries
    val options =
        forms.map { choice ->
            when (choice) {
                SectionForm.Grid -> GlyphTab(Glyph.Grid, stringResource(R.string.edit_form_grid))
                SectionForm.Row -> GlyphTab(Glyph.Row, stringResource(R.string.edit_form_row))
            }
        }
    return { GlyphTabs(options = options, selected = forms.indexOf(form), onSelect = { onForm(forms[it]) }) }
}
