package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.formOf
import io.github.hazymorning.zuhause.room.SectionKind
import io.github.hazymorning.zuhause.room.title
import io.github.hazymorning.zuhause.setForm
import io.github.hazymorning.zuhause.sheet.SheetKey

/**
 * A section of a page in edit mode, from the pencil in its heading: under its name and its page's, the form it shows
 * what it holds in, a grid or a row that scrolls sideways, in words. The choice applies at once.
 */
@Composable
internal fun sectionEditPage(app: App, key: SheetKey.EditSection): EditPage {
    val section = key.section
    val form by app.state.collectUiState { state -> state.layout?.formOf(section) ?: SectionForm.Grid }
    val room by app.state.collectUiState { state ->
        (section as? Section.InRoom)?.let { inRoom -> state.layout?.run { rooms.find { it.id == inRoom.room }?.name } }
    }
    val title =
        when (section) {
            Section.Rooms -> stringResource(R.string.home_rooms)
            Section.Favourites -> stringResource(R.string.home_favourites)
            is Section.InRoom -> {
                SectionKind.entries.find { it.name == section.kind }?.let { stringResource(it.title) }.orEmpty()
            }
        }
    val page = if (section is Section.InRoom) room ?: stringResource(R.string.room_more_name) else tabName(Tab.Home)
    val forms = SectionForm.entries
    return EditPage(title = title, subtitle = page) {
        Field(stringResource(R.string.edit_form)) {
            Tabs(
                options =
                forms.map { choice ->
                    when (choice) {
                        SectionForm.Grid -> stringResource(R.string.edit_form_grid)
                        SectionForm.Row -> stringResource(R.string.edit_form_row)
                    }
                },
                selected = forms.indexOf(form),
                onSelect = { app.setForm(section, forms[it]) },
            )
        }
    }
}
