package io.github.hazymorning.zuhause.media

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.card.SourceCard
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.navigation.TabHeader
import io.github.hazymorning.zuhause.design.state.MessageState
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.edit.GridEdit
import io.github.hazymorning.zuhause.edit.MovingPart
import io.github.hazymorning.zuhause.edit.RemoteEdit
import io.github.hazymorning.zuhause.edit.ReorderGrid
import io.github.hazymorning.zuhause.edit.rememberDragScroll
import io.github.hazymorning.zuhause.layout.LayoutKey

/**
 * The remote in edit mode, under the remote's own head: the TVs it offers, as tiles two to a row; then each TV's
 * sources, under the TV's name once more than one TV has any. The TV the remote drives and each TV's input stand
 * chosen as outside edit mode, but a tap on a tile opens its sheet rather than choosing it, and a tile set down on
 * the edit bar leaves the remote.
 */
@Composable
internal fun RemoteInEditMode(state: RemoteUiState, contentPadding: PaddingValues, edit: RemoteEdit) {
    val byId = state.tvs.associateBy { it.id }
    val withSources = state.tvs.filter { it.capabilities.canSelectSource && it.shownSources(state).isNotEmpty() }
    val isNamed = withSources.size > 1
    val shape = RoundedCornerShape(Radii.key)
    val scroll = rememberDragScroll(rememberLazyListState())
    HeaderList(
        header = { TabHeader(title = stringResource(R.string.remote_title)) },
        contentPadding = contentPadding,
        scroll = scroll,
    ) {
        if (state.tvs.isEmpty()) {
            item(key = EMPTY) {
                MessageState(
                    glyph = Glyph.Tv,
                    title = stringResource(R.string.remote_empty_title),
                    message = stringResource(R.string.remote_empty_body),
                    modifier = Modifier.padding(vertical = Spacing.xxxl),
                )
            }
        } else {
            item(key = TVS) {
                Tiles(
                    title = stringResource(R.string.edit_remote_tvs),
                    items = state.tvs.map { it.id },
                    edit =
                    GridEdit(
                        isEditing = true,
                        actions = edit.tvs,
                        label = { byId[it]?.name.orEmpty() },
                        scroll = scroll,
                        hasGrips = false,
                    ),
                    shape = shape,
                ) { id -> byId[id]?.let { SourceCard(name = it.name, isSelected = id == state.tv?.id, onTap = {}) } }
            }
        }
        withSources.forEach { tv ->
            item(key = SOURCES + tv.id.value) {
                Tiles(
                    title =
                    if (isNamed) {
                        stringResource(R.string.edit_remote_sources_of, tv.name)
                    } else {
                        stringResource(R.string.remote_sources)
                    },
                    items = tv.shownSources(state),
                    edit =
                    GridEdit(
                        isEditing = true,
                        actions = edit.sources(tv.id),
                        label = { it },
                        scroll = scroll,
                        hasGrips = false,
                    ),
                    shape = shape,
                ) { source -> SourceCard(name = source, isSelected = source == tv.media?.source, onTap = {}) }
            }
        }
    }
}

// A section of the remote in edit mode: its [title] over its tiles, two to a row.
@Composable
private fun <K : Any> Tiles(
    title: String,
    items: List<K>,
    edit: GridEdit<K>,
    shape: Shape,
    item: @Composable (K) -> Unit,
) {
    MovingPart(modifier = Modifier.padding(horizontal = Spacing.page)) {
        Section {
            SectionHeader(title = title)
            ReorderGrid(items = items, isWide = { false }, edit = edit, shape = shape, item = item)
        }
    }
}

// The sources of this TV that the remote shows.
private fun PlayerUiState.shownSources(state: RemoteUiState): List<String> =
    media?.sources.orEmpty().filter { LayoutKey.Source(id, it) !in state.hidden }

private const val EMPTY = "empty"
private const val TVS = "tvs"
private const val SOURCES = "sources:"
