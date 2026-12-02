package io.github.hazymorning.zuhause.media

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridActions
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.RemovedGrid
import io.github.hazymorning.zuhause.edit.RemovedPart
import io.github.hazymorning.zuhause.edit.RemovedSection
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.TabEditHeader
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The remote in edit mode: the picker's TVs as tiles two to a row, the picked one raised, a tap picking one and its
 * badge taking it out of the picker; then the picked TV's sources, each badge taking one out of its grid; then what
 * was taken out, faint, each with a plus.
 */
@Composable
internal fun RemoteInEditMode(
    state: RemoteUiState,
    onBack: () -> Unit,
    onPick: (ControlId) -> Unit,
    contentPadding: PaddingValues,
    edit: RemoteEdit,
) {
    val bar = edit.bar
    val tv = state.tv
    val byId = state.allTvs.associateBy { it.id }
    val offered = state.tvs.map { it.id }.toSet()
    val removedTvs = state.allTvs.map { it.id }.filter { it !in offered }
    val page = Modifier.padding(horizontal = Spacing.page)
    val shape = RoundedCornerShape(Radii.source)
    BackHandler(enabled = bar.isEditing, onBack = bar.onDone)
    HeaderList(header = { TabEditHeader(bar = bar, onBack = onBack) }, contentPadding = contentPadding) {
        if (state.allTvs.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                )
            }
        } else {
            item(key = TVS) {
                Section(modifier = page) {
                    SectionHeader(title = stringResource(R.string.edit_remote_tvs))
                    ReorderGrid(
                        items = state.tvs.map { it.id },
                        isWide = { false },
                        edit =
                        GridEdit(
                            bar = bar,
                            actions = GridActions(onTap = onPick, onRemove = edit.onRemoveTv),
                            label = { byId[it]?.name.orEmpty() },
                        ),
                        shape = shape,
                    ) { id -> byId[id]?.let { SourceCard(name = it.name, isSelected = id == tv?.id, onTap = {}) } }
                }
            }
        }
        if (tv != null && tv.capabilities.canSelectSource) {
            item(key = SOURCES) { Sources(tv = tv, edit = edit, modifier = page) }
        }
        if (removedTvs.isNotEmpty() || state.removedSources.isNotEmpty()) {
            item(key = REMOVED) {
                RemovedSection(
                    modifier = Modifier.animateItem(fadeInSpec = Motion.fade(), fadeOutSpec = Motion.fade()).then(page),
                ) {
                    RemovedPart(isShown = removedTvs.isNotEmpty()) {
                        RemovedGrid(
                            items = removedTvs,
                            isWide = { false },
                            label = { byId[it]?.name.orEmpty() },
                            onRestore = edit.onRestoreTv,
                            shape = shape,
                        ) { id -> byId[id]?.let { SourceCard(name = it.name, isSelected = false, onTap = {}) } }
                    }
                    if (tv != null) {
                        RemovedPart(isShown = state.removedSources.isNotEmpty()) {
                            RemovedGrid(
                                items = state.removedSources,
                                isWide = { false },
                                label = { it },
                                onRestore = { edit.onRestoreSource(tv.id, it) },
                                shape = shape,
                            ) { source -> SourceCard(name = source, isSelected = false, onTap = {}) }
                        }
                    }
                }
            }
        }
    }
}

// The picked TV's sources, two to a row, each with the badge that takes it out of the grid.
@Composable
private fun Sources(tv: PlayerUiState, edit: RemoteEdit, modifier: Modifier) {
    val media = tv.media
    Section(modifier = modifier) {
        SectionHeader(title = stringResource(R.string.edit_remote_sources))
        ReorderGrid(
            items = media?.sources.orEmpty(),
            isWide = { false },
            edit =
            GridEdit(
                bar = edit.bar,
                actions = GridActions(onRemove = { edit.onRemoveSource(tv.id, it) }),
                label = { it },
            ),
            shape = RoundedCornerShape(Radii.source),
        ) { source -> SourceCard(name = source, isSelected = source == media?.source, onTap = {}) }
    }
}

private const val EMPTY = "empty"
private const val TVS = "tvs"
private const val SOURCES = "sources"
private const val REMOVED = "removed"
