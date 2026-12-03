package io.github.hazymorning.zuhause.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.edit.EditHint
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.HiddenGrid
import io.github.hazymorning.zuhause.edit.HiddenPart
import io.github.hazymorning.zuhause.edit.HiddenSection
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.TabEditHeader
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * The remote in edit mode: the TVs the remote offers, as tiles two to a row; then each TV's sources, under the TV's
 * name once more than one TV has any; then what is hidden on the remote, faint. The TV the remote drives and each
 * TV's input stand chosen as outside edit mode, but a tap on a tile opens its sheet, which hides it on the remote or
 * shows it again, rather than choosing it.
 */
@Composable
internal fun RemoteInEditMode(state: RemoteUiState, contentPadding: PaddingValues, edit: RemoteEdit) {
    val bar = edit.bar
    val byId = state.allTvs.associateBy { it.id }
    val offered = state.tvs.map { it.id }.toSet()
    val hiddenTvs = state.allTvs.map { it.id }.filter { it !in offered }
    val withSources = state.tvs.filter { it.capabilities.canSelectSource && it.media?.sources.orEmpty().isNotEmpty() }
    val isNamed = withSources.size > 1
    val sources = withSources.associate { tv -> tv.id to tv.media?.sources.orEmpty().partition { tv.shows(it, state) } }
    val anyHidden = hiddenTvs.isNotEmpty() || sources.values.any { (_, hidden) -> hidden.isNotEmpty() }
    val page = Modifier.padding(horizontal = Spacing.page)
    val shape = RoundedCornerShape(Radii.key)
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    HeaderList(
        header = { TabEditHeader(bar = bar, hint = stringResource(R.string.edit_hint_tap)) },
        contentPadding = contentPadding,
    ) {
        if (state.allTvs.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
                )
            }
        }
        if (state.tvs.isNotEmpty()) {
            item(key = TVS) {
                Section(modifier = page) {
                    SectionHeader(title = stringResource(R.string.edit_remote_tvs))
                    ReorderGrid(
                        items = state.tvs.map { it.id },
                        isWide = { false },
                        edit =
                        GridEdit(
                            bar = bar,
                            actions = GridActions(onTap = edit.onTv),
                            label = { byId[it]?.name.orEmpty() },
                        ),
                        shape = shape,
                    ) { id ->
                        byId[id]?.let { SourceCard(name = it.name, isSelected = id == state.tv?.id, onTap = {}) }
                    }
                }
            }
        }
        withSources.forEach { tv ->
            val shown = sources[tv.id]?.first.orEmpty()
            if (shown.isNotEmpty()) {
                item(key = SOURCES + tv.id.value) {
                    Section(modifier = page) {
                        SectionHeader(
                            title =
                            if (isNamed) {
                                stringResource(R.string.edit_remote_sources_of, tv.name)
                            } else {
                                stringResource(R.string.edit_remote_sources)
                            },
                        )
                        ReorderGrid(
                            items = shown,
                            isWide = { false },
                            edit =
                            GridEdit(
                                bar = bar,
                                actions = GridActions(onTap = { edit.onSource(tv.id, it) }),
                                label = { it },
                            ),
                            shape = shape,
                        ) { source -> SourceCard(name = source, isSelected = source == tv.media?.source, onTap = {}) }
                    }
                }
            }
        }
        if (anyHidden) {
            item(key = HIDDEN) {
                HiddenSection(
                    modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()).then(page),
                ) {
                    HiddenPart(isShown = hiddenTvs.isNotEmpty()) {
                        HiddenGrid(
                            items = hiddenTvs,
                            isWide = { false },
                            label = { byId[it]?.name.orEmpty() },
                            onTap = edit.onTv,
                            shape = shape,
                        ) { id -> byId[id]?.let { SourceCard(name = it.name, isSelected = false, onTap = {}) } }
                    }
                    withSources.forEach { tv ->
                        val hidden = sources[tv.id]?.second.orEmpty()
                        key(tv.id) {
                            HiddenPart(isShown = hidden.isNotEmpty()) {
                                HiddenSources(
                                    tv = tv,
                                    sources = hidden,
                                    isNamed = isNamed,
                                    onTap = { edit.onSource(tv.id, it) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// A TV's sources hidden on the remote, under the TV's name once more than one TV has any, which stands a little
// apart from what is above it.
@Composable
private fun HiddenSources(tv: PlayerUiState, sources: List<String>, isNamed: Boolean, onTap: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        if (isNamed) {
            EditHint(
                text = stringResource(R.string.edit_remote_sources_of, tv.name),
                modifier = Modifier.padding(top = Spacing.s),
            )
        }
        HiddenGrid(
            items = sources,
            isWide = { false },
            label = { it },
            onTap = onTap,
            shape = RoundedCornerShape(Radii.key),
        ) { source -> SourceCard(name = source, isSelected = false, onTap = {}) }
    }
}

// Whether the remote shows this TV's [source], as edit mode lists it.
private fun PlayerUiState.shows(source: String, state: RemoteUiState) = LayoutKey.Source(id, source) !in state.hidden

private const val EMPTY = "empty"
private const val TVS = "tvs"
private const val SOURCES = "sources:"
private const val HIDDEN = "hidden"
