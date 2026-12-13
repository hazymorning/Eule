package io.github.hazymorning.balm.ui.dashboard

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.res.stringResource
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

@Composable
internal fun EditBar(background: Color, ink: Color, muted: Color, onDone: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(color = background, contentColor = ink, shadowElevation = if (palette.isDark) 0.dp else 2.dp) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .heightIn(min = 72.dp)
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
                modifier = Modifier.heightIn(min = 44.dp),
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
                .padding(horizontal = Space.l, vertical = Space.m),
        )
    }
}

@Composable
internal fun BinBar(background: Color, over: Boolean) {
    val palette = BalmTheme.palette
    // No warning red: over the bin the pill takes the ink, as everything chosen does.
    val tone by animateColorAsState(if (over) palette.ink else palette.surface)
    Surface(color = background, shadowElevation = if (palette.isDark) 0.dp else 2.dp) {
        Box(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = Space.l, vertical = Space.m)) {
            Surface(
                shape = CircleShape,
                color = tone,
                contentColor = if (over) palette.canvas else palette.inkMuted,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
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

/** [leads] names the page's views that the module links to, such as the rooms its cards open. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ModuleSheet(
    block: Block,
    uses: String?,
    leads: List<String>,
    onLead: (index: Int) -> Unit,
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
    ) {
        Column(Modifier.verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = Space.l)) {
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
            if (leads.isNotEmpty()) {
                FlowRow(
                    Modifier.padding(horizontal = Space.screen).padding(bottom = Space.xl),
                    horizontalArrangement = Arrangement.spacedBy(Space.s),
                    verticalArrangement = Arrangement.spacedBy(Space.s),
                ) {
                    leads.forEachIndexed { index, name -> LeadButton(name) { onLead(index) } }
                }
            }
            Row(
                Modifier.padding(horizontal = Space.screen).padding(bottom = Space.m),
                horizontalArrangement = Arrangement.spacedBy(Space.m),
            ) {
                MoveButton(stringResource(R.string.block_move_up), Icons.MoveUp, canMoveUp, Modifier.weight(1f)) {
                    onMove(true)
                }
                MoveButton(stringResource(R.string.block_move_down), Icons.MoveDown, canMoveDown, Modifier.weight(1f)) {
                    onMove(false)
                }
            }
            SheetRow(stringResource(R.string.module_edit), Icons.Edit, onEdit)
            SheetRow(stringResource(R.string.module_add_below), Icons.Add, onAddBelow)
            SheetRow(stringResource(R.string.block_rename), Icons.Rename, onRename)
            SheetRow(stringResource(R.string.block_duplicate), Icons.Copy, onDuplicate)
            SheetRow(stringResource(R.string.module_hide), Icons.Hide, onHide)
            SheetRow(stringResource(R.string.action_delete), Icons.Delete, onDelete)
        }
    }
}

@Composable
private fun LeadButton(name: String, onClick: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = palette.surface,
        contentColor = palette.ink,
        modifier = Modifier.heightIn(min = 44.dp),
    ) {
        Row(
            Modifier.padding(start = Space.l, end = Space.m, top = Space.s + Space.xs, bottom = Space.s + Space.xs),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(name, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Spacer(Modifier.size(Space.xs))
            Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkMuted, modifier = Modifier.size(18.dp))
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
private fun SheetRow(text: String, icon: ImageVector, onClick: () -> Unit) {
    val palette = BalmTheme.palette
    Surface(onClick = onClick, color = Color.Transparent, contentColor = palette.ink, modifier = Modifier.fillMaxWidth()) {
        Row(
            Modifier.heightIn(min = 56.dp).padding(horizontal = Space.screen, vertical = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, contentDescription = null, tint = palette.inkMuted)
            Spacer(Modifier.size(Space.l + Space.xs))
            Text(text, style = MaterialTheme.typography.bodyLarge)
        }
    }
}

internal fun usesOf(graph: AppGraph, block: Block): String? {
    val catalog = graph.catalog.catalog.value
    val names = EntityRefs.inModule(block.content, catalog).map { catalog?.entity(it)?.friendlyName ?: it }.sorted()
    return names.takeIf { it.isNotEmpty() }?.joinToString(", ")
}

// Hidden modules are skipped, so that every move changes what the dashboard shows.
internal fun moveTarget(graph: AppGraph, id: String, up: Boolean): Pair<Int, Int>? {
    val modules = graph.library.library.value.of(BlockKind.MODULE)
    val from = modules.indexOfFirst { it.id == id }
    if (from < 0) return null
    val range = if (up) (from - 1 downTo 0) else (from + 1 until modules.size)
    val to = range.firstOrNull { modules[it].enabled } ?: return null
    return from to to
}
