package io.github.hazymorning.malu.ui.blocks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.content.Cards
import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.content.Transfer
import io.github.hazymorning.malu.content.withMaluStyle
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.ui.Card
import io.github.hazymorning.malu.ui.Field
import io.github.hazymorning.malu.ui.Header
import io.github.hazymorning.malu.ui.PrimaryButton
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.dashboard.usesOf
import io.github.hazymorning.malu.ui.settings.BackupQuestion
import io.github.hazymorning.malu.ui.settings.icon
import io.github.hazymorning.malu.ui.settings.rememberTransfer
import io.github.hazymorning.malu.ui.settings.title
import io.github.hazymorning.malu.ui.switchColors
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Space
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun BlocksScreen(graph: AppGraph, kind: BlockKind, onBack: () -> Unit, onOpen: (String) -> Unit, onAddCard: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val ready by graph.ready.collectAsStateWithLifecycle()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val loadFailed by graph.library.loadFailed.collectAsStateWithLifecycle()
    val blocks = library.of(kind)
    val listState = rememberLazyListState()
    val reorder = rememberReorderState(listState, blocks.map { it.id }) { from, to -> graph.library.move(kind, from, to) }
    var naming by rememberSaveable { mutableStateOf<String?>(null) }
    var namingText by rememberSaveable { mutableStateOf("") }
    // The file picker may outlive this process; the entry is found again by its ID.
    var exporting by rememberSaveable { mutableStateOf<String?>(null) }

    fun say(text: String, action: String? = null, onAction: () -> Unit = {}) {
        scope.launch {
            snackbars.currentSnackbarData?.dismiss()
            if (snackbars.showSnackbar(text, actionLabel = action) == SnackbarResult.ActionPerformed) onAction()
        }
    }

    val transfer = rememberTransfer(graph, ::say)
    val exportFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument(kind.mimeType)) { uri ->
        val block = exporting?.let { graph.library.library.value[it] }
        exporting = null
        if (uri != null && block != null) {
            scope.launch {
                val saved = runCatching { Transfer.write(context, uri, block.content) }.isSuccess
                say(resources.getString(if (saved) R.string.file_saved else R.string.file_write_failed))
            }
        }
    }

    // A module is added as a card from the picker, which also offers HTML of one's own.
    fun create() {
        if (kind == BlockKind.MODULE) return onAddCard()
        naming = NEW
        namingText = resources.getString(kind.defaultName, blocks.size + 1)
    }

    // An empty list of stylesheets offers first the style that Malu's cards are made for.
    fun addMaluStyle() {
        graph.library.update { it.withMaluStyle(MaluStyle.blocks(Cards.Texts(context))) }
        say(resources.getString(R.string.card_style_added))
    }

    fun delete(block: Block) {
        val removed = graph.library.delete(block.id) ?: return
        say(resources.getString(R.string.block_deleted, block.name), resources.getString(R.string.action_undo)) {
            graph.library.restore(removed)
        }
    }

    fun share(block: Block) {
        scope.launch {
            try {
                context.startActivity(Transfer.shareIntent(context, Transfer.fileName(block), kind.mimeType, block.content))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                say(resources.getString(R.string.share_failed))
            }
        }
    }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 132.dp),
            verticalArrangement = Arrangement.spacedBy(Space.m),
        ) {
            item(key = "header") {
                Header(
                    title = stringResource(kind.title),
                    subtitle = stringResource(kind.description),
                    onBack = onBack,
                    actions = {
                        IconButton(onClick = transfer::pick) {
                            Icon(Icons.Upload, contentDescription = stringResource(R.string.import_file))
                        }
                    },
                )
            }
            if (loadFailed) {
                item(key = "problem") {
                    Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                        Column(Modifier.padding(Space.xl), verticalArrangement = Arrangement.spacedBy(Space.m)) {
                            Text(stringResource(R.string.library_unreadable), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.library_unreadable_message),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaluTheme.palette.inkMuted,
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                                QuietButton(stringResource(R.string.import_file), transfer::pick)
                                QuietButton(stringResource(R.string.action_dismiss), graph.library::dismissLoadFailure)
                            }
                        }
                    }
                }
            }
            when {
                !ready -> item(key = "loading") {
                    StateMessage(
                        title = stringResource(R.string.library_loading),
                        message = stringResource(R.string.library_loading_message),
                        loading = true,
                        modifier = Modifier.heightIn(min = 360.dp),
                    )
                }
                blocks.isEmpty() -> item(key = "empty") {
                    StateMessage(
                        title = stringResource(kind.emptyTitle),
                        message = stringResource(kind.emptyMessage),
                        icon = kind.icon,
                        action = if (kind == BlockKind.STYLE) {
                            stringResource(R.string.card_style_add) to ::addMaluStyle
                        } else {
                            stringResource(kind.create) to ::create
                        },
                        secondary = if (kind == BlockKind.STYLE) {
                            stringResource(R.string.styles_new) to ::create
                        } else {
                            stringResource(R.string.import_file) to transfer::pick
                        },
                        modifier = Modifier.heightIn(min = 360.dp),
                    )
                }
                else -> items(blocks, key = { it.id }) { block ->
                    val index = blocks.indexOf(block)
                    val dragging = reorder.dragging == block.id
                    BlockRow(
                        block = block,
                        uses = if (kind == BlockKind.MODULE) remember(block.content) { usesOf(graph, block) } else null,
                        dragging = dragging,
                        modifier = Modifier
                            .then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                            .graphicsLayer { translationY = if (dragging) reorder.offset else 0f },
                        handle = Modifier.pointerInput(block.id) {
                            detectVerticalDragGestures(
                                onDragStart = { reorder.start(block.id) },
                                onDragEnd = reorder::end,
                                onDragCancel = reorder::end,
                                onVerticalDrag = { change, amount ->
                                    change.consume()
                                    reorder.drag(amount)
                                },
                            )
                        },
                        canMoveUp = index > 0,
                        canMoveDown = index < blocks.lastIndex,
                        onMove = { by -> graph.library.move(kind, index, index + by) },
                        onOpen = { onOpen(block.id) },
                        onEnabled = { graph.library.setEnabled(block.id, it) },
                        onRename = {
                            naming = block.id
                            namingText = block.name
                        },
                        onDuplicate = {
                            graph.library.duplicate(block.id, resources.getString(R.string.block_copy_name, block.name))
                        },
                        onExport = {
                            exporting = block.id
                            exportFile.launch(Transfer.fileName(block))
                        },
                        onShare = { share(block) },
                        onDelete = { delete(block) },
                    )
                }
            }
        }
        var bar by remember { mutableIntStateOf(0) }
        val creating = ready && blocks.isNotEmpty()
        if (creating) {
            PrimaryButton(
                text = stringResource(kind.create),
                onClick = ::create,
                icon = Icons.Add,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .onSizeChanged { bar = it.height }
                    .navigationBarsPadding()
                    .padding(Space.xl)
                    .testTag("new-block"),
            )
        }
        // Above the button while there is one, however tall the system's bar under it is.
        val lift = with(LocalDensity.current) { bar.toDp() }
        Toasts(snackbars, Modifier.align(Alignment.BottomCenter).then(if (creating) Modifier.padding(bottom = lift) else Modifier.navigationBarsPadding()))
    }

    naming?.let { target ->
        NameDialog(
            title = stringResource(if (target == NEW) kind.create else R.string.block_rename),
            confirm = stringResource(if (target == NEW) R.string.action_create else R.string.action_rename),
            initial = namingText,
            onConfirm = { name ->
                naming = null
                if (target == NEW) {
                    val block = graph.library.add(kind, name, resources.getString(kind.starter))
                    onOpen(block.id)
                } else {
                    graph.library.rename(target, name)
                }
            },
            onDismiss = { naming = null },
        )
    }

    BackupQuestion(transfer, graph, ::say)
}

@Composable
private fun BlockRow(
    block: Block,
    uses: String?,
    dragging: Boolean,
    modifier: Modifier,
    handle: Modifier,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onOpen: () -> Unit,
    onEnabled: (Boolean) -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    val palette = MaluTheme.palette
    var menu by remember { mutableStateOf(false) }
    val moveUp = stringResource(R.string.block_move_up)
    val moveDown = stringResource(R.string.block_move_down)
    val rename = stringResource(R.string.block_rename)
    val duplicate = stringResource(R.string.block_duplicate)
    val delete = stringResource(R.string.action_delete)
    val lines = remember(block.content) { block.content.lineSequence().count() }
    Card(
        onClick = onOpen,
        modifier = modifier
            .padding(horizontal = Space.l)
            .fillMaxWidth()
            .graphicsLayer { if (dragging) shadowElevation = 12.dp.toPx() }
            .semantics {
                customActions = buildList {
                    if (canMoveUp) add(CustomAccessibilityAction(moveUp) { onMove(-1); true })
                    if (canMoveDown) add(CustomAccessibilityAction(moveDown) { onMove(1); true })
                    add(CustomAccessibilityAction(rename) { onRename(); true })
                    add(CustomAccessibilityAction(duplicate) { onDuplicate(); true })
                    add(CustomAccessibilityAction(delete) { onDelete(); true })
                }
            },
    ) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 80.dp).padding(start = Space.s, end = Space.s, top = Space.m, bottom = Space.m),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(handle.size(48.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.DragHandle, contentDescription = null, tint = palette.inkFaint)
            }
            Spacer(Modifier.size(Space.xs))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(block.name, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                val about = uses ?: pluralStringResource(R.plurals.block_lines, lines, lines)
                Text(
                    if (block.enabled) about else stringResource(R.string.block_off, about),
                    style = MaterialTheme.typography.bodyMedium,
                    color = palette.inkMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.size(Space.s))
            val switchLabel = stringResource(R.string.block_enabled, block.name)
            Switch(
                checked = block.enabled,
                onCheckedChange = onEnabled,
                colors = switchColors(),
                modifier = Modifier.semantics { contentDescription = switchLabel },
            )
            Box {
                IconButton(onClick = { menu = true }) {
                    Icon(Icons.More, contentDescription = stringResource(R.string.block_more, block.name))
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = MaterialTheme.shapes.medium) {
                    MenuItem(rename, Icons.Edit) { menu = false; onRename() }
                    MenuItem(duplicate, Icons.Copy) { menu = false; onDuplicate() }
                    MenuItem(stringResource(R.string.block_export), Icons.Download) { menu = false; onExport() }
                    MenuItem(stringResource(R.string.block_share), Icons.Share) { menu = false; onShare() }
                    MenuItem(delete, Icons.Delete) { menu = false; onDelete() }
                }
            }
        }
    }
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(icon, contentDescription = null) },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = Space.l + Space.xs, vertical = Space.s),
        modifier = Modifier.height(52.dp),
    )
}

/** Asks for a name, starting from [initial]; [onConfirm] gets it trimmed, and only when it is not empty. */
@Composable
fun NameDialog(
    title: String,
    confirm: String,
    initial: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val name = rememberTextFieldState(initial)
    val valid = name.text.isNotBlank()
    val done = { if (name.text.isNotBlank()) onConfirm(name.text.toString().trim()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        // A dialog is a window of its own, outside the root that exposes test tags.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(title) },
        text = {
            Field(
                state = name,
                label = stringResource(R.string.block_name),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                onKeyboardAction = { done() },
                fieldModifier = Modifier.testTag("block-name"),
            )
        },
        confirmButton = { QuietButton(confirm, done, enabled = valid, modifier = Modifier.testTag("confirm-name")) },
        dismissButton = { QuietButton(stringResource(R.string.action_cancel), onDismiss) },
    )
}

private const val NEW = "\u0000new"

private val BlockKind.description: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_description
        BlockKind.MODULE -> R.string.modules_description
        BlockKind.SCRIPT -> R.string.scripts_description
    }

private val BlockKind.emptyTitle: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_empty
        BlockKind.MODULE -> R.string.modules_empty
        BlockKind.SCRIPT -> R.string.scripts_empty
    }

private val BlockKind.emptyMessage: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_empty_message
        BlockKind.MODULE -> R.string.modules_empty_message
        BlockKind.SCRIPT -> R.string.scripts_empty_message
    }

private val BlockKind.create: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_new
        BlockKind.MODULE -> R.string.card_add
        BlockKind.SCRIPT -> R.string.scripts_new
    }

private val BlockKind.defaultName: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_default_name
        BlockKind.MODULE -> R.string.modules_default_name
        BlockKind.SCRIPT -> R.string.scripts_default_name
    }

private val BlockKind.starter: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.styles_starter
        BlockKind.MODULE -> R.string.modules_starter
        BlockKind.SCRIPT -> R.string.scripts_starter
    }
