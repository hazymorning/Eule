package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.Labelled
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.navigation.Tab
import io.github.hazymorning.zuhause.design.navigation.tabName
import io.github.hazymorning.zuhause.design.settings.OpensRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetGap
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.RoomId
import io.github.hazymorning.zuhause.home.homeRooms
import io.github.hazymorning.zuhause.home.pageCards
import io.github.hazymorning.zuhause.layout.GroupTopic
import io.github.hazymorning.zuhause.layout.Section
import io.github.hazymorning.zuhause.layout.SectionForm
import io.github.hazymorning.zuhause.layout.formOf
import io.github.hazymorning.zuhause.layout.subject
import io.github.hazymorning.zuhause.layout.topic
import io.github.hazymorning.zuhause.room.title
import io.github.hazymorning.zuhause.setForm
import io.github.hazymorning.zuhause.sheet.AddPlace
import io.github.hazymorning.zuhause.sheet.SheetKey
import io.github.hazymorning.zuhause.sheet.Sheets

/**
 * A section of a page in edit mode, from its heading, under its name and its page's: first the form it shows what it
 * holds in, a grid or a row that scrolls sideways, or, for cards, icons or buttons three to a row, each its icon over
 * its name, as tabs where they fit one row and else as the first row of the group, which unfolds them, as a
 * thermostat's modes do; then, as the rows of one group, its name, typed right in its row, and what it holds with how
 * many, which opens the list of what can stand in it. Home's weather has its name alone. Taking it off the page stands
 * at the foot, in its words, and ends with [onDone]. Each change applies at once. Null once the section is gone.
 */
@Composable
internal fun sectionEditPage(app: App, sheets: Sheets, key: SheetKey.EditSection, onDone: () -> Unit): EditPage? {
    val state by app.state.collectUiState { sectionEditUiState(it, key.section) }
    val shown = state ?: return null
    val section = shown.section
    val automatic = shown.automatic ?: stringResource(automaticName(section, shown.topic))
    val name = shown.name ?: automatic
    val page = shown.room?.let { shown.page ?: stringResource(R.string.room_more_name) } ?: tabName(Tab.Home)
    val remove =
        SheetAction(stringResource(R.string.edit_remove_section), onTap = {
            app.removeSectionOf(shown)
            onDone()
        })
    return EditPage(title = name, subtitle = page, actions = listOf(remove)) {
        Column(verticalArrangement = Arrangement.spacedBy(SheetGap)) {
            val forms = formsOf(section)
            val view = stringResource(R.string.edit_view)
            val isTabs = section != Section.Weather && forms.size <= MOST_TABS
            if (isTabs) Labelled(view) { FormTabs(form = shown.form, forms = forms) { app.setForm(section, it) } }
            val label = stringResource(R.string.edit_name)
            val rows =
                buildList<@Composable () -> Unit> {
                    if (section != Section.Weather && !isTabs) {
                        add {
                            DropdownRow(
                                label = view,
                                options = forms.map { stringResource(formName(it)) },
                                selected = forms.indexOf(shown.form).takeIf { it >= 0 },
                                onSelect = { app.setForm(section, forms[it]) },
                            )
                        }
                    }
                    add {
                        NameField(name = name, automatic = automatic, label = label) {
                            app.rename(section.subject, it)
                        }
                    }
                    if (section != Section.Weather) {
                        val holds = if (section == Section.Rooms) R.string.home_rooms else R.string.edit_tiles
                        add {
                            OpensRow(
                                label = stringResource(holds),
                                value = shown.count.toString(),
                                onTap = { sheets.open(SheetKey.Add(AddPlace.Of(section))) },
                            )
                        }
                    }
                }
            SettingsGroup(rows = rows)
        }
    }
}

/**
 * A section of a page as its sheet shows it: the [name] the user gave it, else null, the [automatic] one it was made
 * with, if it was, else the one its kind ([topic]) or what it is gives it, the [page] it is on, a room's name where it
 * is a room's ([room]), its [form] and how many cards or rooms it holds ([count]).
 */
internal data class SectionEditUiState(
    val section: Section,
    val name: String?,
    val automatic: String?,
    val topic: GroupTopic?,
    val page: String?,
    val room: RoomId?,
    val form: SectionForm,
    val count: Int,
)

/** [section] in [state] as its sheet shows it; null once it is gone. */
internal fun sectionEditUiState(state: AppState, section: Section): SectionEditUiState? {
    val layout = state.layout ?: return null
    return when (section) {
        is Section.Group -> {
            val room = layout.rooms.find { room -> room.groups.any { it.id == section.group } } ?: return null
            val group = room.groups.first { it.id == section.group }
            val onPage = room.pageCards().map { it.key }.toSet()
            SectionEditUiState(
                section = section,
                name = group.name.takeIf { it != group.generatedName },
                automatic = group.generatedName,
                topic = group.topic ?: group.cards.firstOrNull()?.cardType?.topic,
                page = room.name,
                room = room.id,
                form = layout.formOf(section),
                count = group.cards.count { it.key in onPage },
            )
        }

        is Section.InRoom -> {
            null
        }

        else -> {
            val home = layout.sections.find { it.section == section } ?: return null
            SectionEditUiState(
                section = section,
                name = home.name.takeIf { it != home.generatedName },
                automatic = home.generatedName,
                topic = null,
                page = null,
                room = null,
                form = layout.formOf(section),
                count =
                when (section) {
                    Section.Rooms -> layout.homeRooms().size
                    Section.Favourites -> layout.favourites.size
                    else -> home.cards.size
                },
            )
        }
    }
}

/** The words a section is named by until the user names it: its kind's, or what it is on Home. */
internal fun automaticName(section: Section, topic: GroupTopic?): Int =
    when (section) {
        Section.Rooms -> R.string.home_rooms
        Section.Favourites -> R.string.home_favourites
        Section.Weather -> R.string.home_forecast
        else -> (topic ?: GroupTopic.Other).title
    }

// Takes the section [shown] off its page: a room's with its cards, Home's alone.
private fun App.removeSectionOf(shown: SectionEditUiState) {
    val room = shown.room
    val section = shown.section
    if (room != null && section is Section.Group) {
        removeSection(room, section.group)
    } else {
        setOnHome(section, isShown = false)
    }
}

// The [forms] a section takes, in words, as one row of tabs: Home's rooms in a grid or a row.
@Composable
private fun FormTabs(form: SectionForm, forms: List<SectionForm>, onSelect: (SectionForm) -> Unit) {
    Tabs(
        options = forms.map { stringResource(formName(it)) },
        selected = forms.indexOf(form).takeIf { it >= 0 },
        onSelect = { onSelect(forms[it]) },
    )
}

// The forms [section] can take: Home's rooms lie as cards alone, in a grid or a row; every other section of cards
// shows them as icons or buttons too.
private fun formsOf(section: Section): List<SectionForm> =
    if (section == Section.Rooms) listOf(SectionForm.Grid, SectionForm.Row) else SectionForm.entries

private fun formName(form: SectionForm): Int =
    when (form) {
        SectionForm.Grid -> R.string.edit_form_grid
        SectionForm.Row -> R.string.edit_form_row
        SectionForm.Icons -> R.string.edit_form_icons
        SectionForm.Buttons -> R.string.edit_form_buttons
    }

// The most forms that stand as tabs in one row, as the most modes of a thermostat do; more unfold from a row.
private const val MOST_TABS = 3
