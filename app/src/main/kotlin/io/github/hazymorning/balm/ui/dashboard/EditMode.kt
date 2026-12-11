package io.github.hazymorning.balm.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ui.PrimaryButton
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import io.github.hazymorning.balm.web.EntityRefs

/** Above the dashboard while it is edited: what to do, and the way out. */
@Composable
internal fun EditBar(background: Color, ink: Color, muted: Color, onDone: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(color = background, contentColor = ink, shadowElevation = if (palette.isDark) 0.dp else 2.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = EditBarHeight)
                .padding(start = Space.screen, end = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(stringResource(R.string.edit_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    stringResource(R.string.edit_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(Space.m))
            Surface(
                onClick = onDone,
                shape = CircleShape,
                color = palette.accent,
                contentColor = palette.onAccent,
                modifier = Modifier.heightIn(min = 44.dp).testTag("edit-done"),
            ) {
                Text(
                    stringResource(R.string.edit_done),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.padding(horizontal = Space.xl, vertical = Space.m),
                )
            }
        }
    }
}

/** Below the dashboard while it is edited: the way to a new card. */
@Composable
internal fun AddBar(background: Color, onAdd: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(color = background, shadowElevation = if (palette.isDark) 0.dp else 2.dp) {
        PrimaryButton(
            text = stringResource(R.string.card_add),
            onClick = onAdd,
            icon = Icons.Add,
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = Space.l, vertical = Space.m)
                .testTag("add-card"),
        )
    }
}

/** In place of the way to a new card while a card is held: the bin, which says when a drop deletes. */
@Composable
internal fun BinBar(background: Color, over: Boolean) {
    val palette = BalmTheme.palette
    val tone by animateColorAsState(if (over) palette.dangerSoft else palette.surface)
    Surface(color = background, shadowElevation = if (palette.isDark) 0.dp else 2.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.l, vertical = Space.m)) {
            Surface(
                shape = CircleShape,
                color = tone,
                contentColor = if (over) palette.onDangerSoft else palette.inkMuted,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("bin"),
            ) {
                Row(
                    Modifier.padding(horizontal = Space.xl, vertical = Space.m),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Icons.Delete, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.size(Space.s + Space.xs))
                    Text(
                        stringResource(if (over) R.string.edit_bin_release else R.string.edit_bin),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

/** What can be done with one module of the dashboard, from changing its code to deleting it. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModuleSheet(
    block: Block,
    uses: String?,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onEdit: () -> Unit,
    onAddBelow: () -> Unit,
    onRename: () -> Unit,
    onMove: (up: Boolean) -> Unit,
    onDuplicate: () -> Unit,
    onHide: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val palette = BalmTheme.palette
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = palette.raised,
        contentColor = palette.ink,
        tonalElevation = 0.dp,
        dragHandle = { BottomSheetDefaults.DragHandle(color = palette.inkFaint.copy(alpha = 0.4f)) },
        // The sheet is a window of its own, outside the root that exposes test tags.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
    ) {
        Column(Modifier.navigationBarsPadding().padding(bottom = Space.l)) {
            Column(
                Modifier.padding(start = Space.screen, end = Space.screen, bottom = Space.l),
                verticalArrangement = Arrangement.spacedBy(Space.xs),
            ) {
                Text(block.name, style = MaterialTheme.typography.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (uses != null) {
                    Text(
                        uses,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(
                Modifier.padding(horizontal = Space.screen).padding(bottom = Space.m),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                MoveButton(stringResource(R.string.block_move_up), Icons.MoveUp, canMoveUp, Modifier.weight(1f).testTag("module-up")) {
                    onMove(true)
                }
                MoveButton(stringResource(R.string.block_move_down), Icons.MoveDown, canMoveDown, Modifier.weight(1f).testTag("module-down")) {
                    onMove(false)
                }
            }
            SheetRow(stringResource(R.string.module_edit), Icons.Edit, onEdit, Modifier.testTag("module-edit"))
            SheetRow(stringResource(R.string.module_add_below), Icons.Add, onAddBelow, Modifier.testTag("module-add-below"))
            SheetRow(stringResource(R.string.block_rename), Icons.Rename, onRename, Modifier.testTag("module-rename"))
            SheetRow(stringResource(R.string.block_duplicate), Icons.Copy, onDuplicate, Modifier.testTag("module-duplicate"))
            SheetRow(stringResource(R.string.module_hide), Icons.Hide, onHide, Modifier.testTag("module-hide"))
            SheetRow(stringResource(R.string.action_delete), Icons.Delete, onDelete, Modifier.testTag("module-delete"), palette.danger)
        }
    }
}

@Composable
private fun MoveButton(text: String, icon: ImageVector, enabled: Boolean, modifier: Modifier, onClick: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = CircleShape,
        color = palette.surface,
        contentColor = if (enabled) palette.ink else palette.inkFaint,
        modifier = modifier.heightIn(min = 52.dp),
    ) {
        Row(
            Modifier.padding(horizontal = Space.l, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(Space.s))
            Text(text, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun SheetRow(text: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier, tint: Color? = null) {
    val palette = BalmTheme.palette
    Surface(onClick = onClick, color = Color.Transparent, contentColor = tint ?: palette.ink, modifier = modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = Space.screen, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = tint ?: palette.inkMuted)
            Spacer(Modifier.size(Space.l + Space.xs))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

/** The names of the entities a module shows, for the line under its name. */
internal fun usesOf(graph: AppGraph, block: Block): String? {
    val catalog = graph.catalog.catalog.value
    val names = EntityRefs.inModule(block.content, catalog).map { catalog?.entity(it)?.friendlyName ?: it }.sorted()
    return names.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

/** The place of a module among those on the dashboard: up or down past the next one that shows. */
internal fun moveTarget(graph: AppGraph, id: String, up: Boolean): Pair<Int, Int>? {
    val modules = graph.library.library.value.of(BlockKind.MODULE)
    val from = modules.indexOfFirst { it.id == id }
    if (from < 0) return null
    val range = if (up) (from - 1 downTo 0) else (from + 1 until modules.size)
    val to = range.firstOrNull { modules[it].enabled } ?: return null
    return from to to
}

internal val EditBarHeight = 72.dp
