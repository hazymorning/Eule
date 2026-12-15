package io.github.hazymorning.malu.ui.blocks

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.input.ImeAction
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
import io.github.hazymorning.malu.design.Elevation
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.BandRow
import io.github.hazymorning.malu.ui.Field
import io.github.hazymorning.malu.ui.LazyBand
import io.github.hazymorning.malu.ui.NoticeBand
import io.github.hazymorning.malu.ui.PageHeader
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.RowIconButton
import io.github.hazymorning.malu.ui.SettingsGroup
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.bandShape
import io.github.hazymorning.malu.ui.dashboard.usesOf
import io.github.hazymorning.malu.ui.settings.BackupQuestion
import io.github.hazymorning.malu.ui.settings.rememberTransfer
import io.github.hazymorning.malu.ui.settings.title
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@Composable
fun BlocksScreen(graph: AppGraph, kind: BlockKind, onBack: () -> Unit, onOpen: (String) -> Unit, onAddCard: () -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val palette = MaluTheme.palette
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val ready by graph.ready.collectAsStateWithLifecycle()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val loadFailed by graph.library.loadFailed.collectAsStateWithLifecycle()
    val catalog by graph.catalog.catalog.collectAsStateWithLifecycle()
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

    // The style Malu's cards are made for, offered while it is missing or switched off.
    val maluStyleThere = blocks.any { MaluStyle.isMalu(it) }
    val offerMaluStyle = ready && kind == BlockKind.STYLE && blocks.none { it.enabled && MaluStyle.isMalu(it) }

    fun addMaluStyle() {
        val done = if (maluStyleThere) R.string.card_style_enabled else R.string.card_style_added
        graph.library.update { it.withMaluStyle(MaluStyle.blocks(Cards.Texts(context), music = MaluStyle.needsMusic(it))) }
        say(resources.getString(done))
    }

    // A part the modules need but the library lacks, such as the music for a player module: offered, never added unasked.
    val offerParts = ready && !offerMaluStyle && MaluStyle.missing(library).any { it.kind == kind }

    fun addParts() {
        val texts = Cards.Texts(context)
        graph.library.update { MaluStyle.added(it, MaluStyle.missing(it), texts) }
        say(resources.getString(R.string.card_music_added))
    }

    // A part of the Malu style the user changed, of which the app has a newer release: the release replaces the changes,
    // which an undo brings back, or the changes stay and the notice goes until the next release.
    fun takeUpdate(block: Block) {
        graph.library.update { library -> library.copy(blocks = library.blocks.map { if (it.id == block.id) MaluStyle.taken(it) else it }) }
        say(resources.getString(R.string.block_update_taken, block.name), resources.getString(R.string.action_undo)) {
            graph.library.update { library -> library.copy(blocks = library.blocks.map { if (it.id == block.id) block else it }) }
        }
    }

    fun keepOwn(block: Block) {
        graph.library.update { library -> library.copy(blocks = library.blocks.map { if (it.id == block.id) MaluStyle.kept(it) else it }) }
        say(resources.getString(R.string.block_update_kept, block.name))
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
            modifier = Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding(),
            contentPadding = PaddingValues(start = Spacing.edge, end = Spacing.edge, bottom = Spacing.foot),
        ) {
            item(key = "header") {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
                    PageHeader(stringResource(kind.title), onBack, hint = stringResource(kind.description))
                    SettingsGroup {
                        if (offerMaluStyle) {
                            band {
                                BandRow(
                                    title = stringResource(if (maluStyleThere) R.string.card_style_enable else R.string.card_style_add),
                                    glyph = Icons.Palette,
                                    onClick = ::addMaluStyle,
                                    modifier = Modifier.testTag("card-style"),
                                )
                            }
                        }
                        if (offerParts) {
                            band {
                                BandRow(
                                    title = stringResource(R.string.card_music_add),
                                    glyph = Icons.Palette,
                                    onClick = ::addParts,
                                    modifier = Modifier.testTag("music-parts"),
                                )
                            }
                        }
                        band {
                            BandRow(
                                title = stringResource(kind.create),
                                glyph = Icons.Add,
                                onClick = ::create,
                                modifier = Modifier.testTag("new-block"),
                            )
                        }
                        band { BandRow(title = stringResource(R.string.import_file), glyph = Icons.Upload, onClick = transfer::pick) }
                    }
                    if (loadFailed) {
                        NoticeBand(
                            title = stringResource(R.string.library_unreadable),
                            message = stringResource(R.string.library_unreadable_message),
                            actions = listOf(
                                stringResource(R.string.import_backup_title) to transfer::pick,
                                stringResource(R.string.action_dismiss) to graph.library::dismissLoadFailure,
                            ),
                        )
                    }
                }
            }
            when {
                !ready -> item(key = "loading") {
                    val loading = stringResource(R.string.library_loading)
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(Spacing.section))
                        Box(Modifier.fillMaxWidth().semantics { contentDescription = loading }, contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                strokeWidth = Sizes.strokeLarge,
                                modifier = Modifier.size(Sizes.spinnerLarge),
                            )
                        }
                    }
                }
                blocks.isEmpty() -> item(key = "empty") {
                    Column(Modifier.fillMaxWidth()) {
                        Spacer(Modifier.height(Spacing.section))
                        Text(
                            stringResource(kind.emptyTitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.inkMuted,
                            modifier = Modifier.padding(horizontal = Spacing.inset),
                        )
                    }
                }
                else -> {
                    // Every card brings the same gap above it, so that one dragged to the top keeps its size; this item
                    // holds the rest of the section's gap.
                    item(key = "gap") { Spacer(Modifier.height(Spacing.listTop)) }
                    itemsIndexed(blocks, key = { _, block -> block.id }) { index, block ->
                        val dragging = reorder.dragging == block.id
                        LazyBand(
                            index = index,
                            count = blocks.size,
                            first = Spacing.between,
                            modifier = Modifier
                                .then(if (dragging) Modifier.zIndex(1f) else Modifier.animateItem())
                                .graphicsLayer { translationY = if (dragging) reorder.offset else 0f },
                        ) {
                            val uses = kind == BlockKind.MODULE && block.enabled && !MaluStyle.isSprite(block.content)
                            // Parts of the Malu style say whether the app keeps them current, the user changed them, or
                            // the app has a newer release than the one they were changed from.
                            val part = MaluStyle.partOf(block)
                            val changed = remember(block.content, block.base) { part != null && MaluStyle.changed(block) }
                            val update = remember(block.content, block.base) { MaluStyle.update(block) != null }
                            BlockRow(
                                block = block,
                                line = when {
                                    !block.enabled -> stringResource(if (kind == BlockKind.MODULE) R.string.block_hidden else R.string.block_off)
                                    update -> stringResource(R.string.block_update_available)
                                    uses -> remember(block.content, catalog) { usesOf(graph, block) }
                                    kind == BlockKind.MODULE -> stringResource(R.string.cards_sprite_line)
                                    changed -> stringResource(R.string.block_part_changed)
                                    part != null -> stringResource(R.string.block_part_current)
                                    else -> null
                                },
                                // The devices a card uses are data and may be many, so they keep to one line; words wrap.
                                lineLines = if (uses) 1 else Int.MAX_VALUE,
                                dragging = dragging,
                                onDragStart = { reorder.start(block.id) },
                                onDrag = reorder::drag,
                                onDragEnd = reorder::end,
                                canMoveUp = index > 0,
                                canMoveDown = index < blocks.lastIndex,
                                onMove = { by -> graph.library.move(kind, index, index + by) },
                                onOpen = { onOpen(block.id) },
                                onToggle = { graph.library.setEnabled(block.id, !block.enabled) },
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
                                onTakeUpdate = if (update) ({ takeUpdate(block) }) else null,
                                onKeepOwn = if (update) ({ keepOwn(block) }) else null,
                            )
                        }
                    }
                }
            }
        }
        Toasts(snackbars, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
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

/**
 * A card, style or script: the handle that drags it, its name over what to know about it, and a menu with the rest.
 * A screen reader offers the moves and the menu's actions on the row itself.
 */
@Composable
private fun BlockRow(
    block: Block,
    line: String?,
    lineLines: Int,
    dragging: Boolean,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    onMove: (Int) -> Unit,
    onOpen: () -> Unit,
    onToggle: () -> Unit,
    onRename: () -> Unit,
    onDuplicate: () -> Unit,
    onExport: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
    onTakeUpdate: (() -> Unit)? = null,
    onKeepOwn: (() -> Unit)? = null,
) {
    val palette = MaluTheme.palette
    var menu by remember { mutableStateOf(false) }
    val moveUp = stringResource(R.string.block_move_up)
    val moveDown = stringResource(R.string.block_move_down)
    val toggle = stringResource(block.toggleLabel)
    val rename = stringResource(R.string.block_rename)
    val duplicate = stringResource(R.string.block_duplicate)
    val delete = stringResource(R.string.action_delete)
    val takeUpdate = stringResource(R.string.block_update_take)
    val keepOwn = stringResource(R.string.block_update_keep)
    val shape = bandShape()
    BandRow(
        title = block.name,
        titleLines = 2,
        state = line,
        stateLines = lineLines,
        onClick = onOpen,
        actions = buildList {
            onTakeUpdate?.let { add(CustomAccessibilityAction(takeUpdate) { it(); true }) }
            onKeepOwn?.let { add(CustomAccessibilityAction(keepOwn) { it(); true }) }
            if (canMoveUp) add(CustomAccessibilityAction(moveUp) { onMove(-1); true })
            if (canMoveDown) add(CustomAccessibilityAction(moveDown) { onMove(1); true })
            add(CustomAccessibilityAction(toggle) { onToggle(); true })
            add(CustomAccessibilityAction(rename) { onRename(); true })
            add(CustomAccessibilityAction(duplicate) { onDuplicate(); true })
            add(CustomAccessibilityAction(delete) { onDelete(); true })
        },
        leadingControl = {
            val handle = Modifier.pointerInput(block.id) {
                detectVerticalDragGestures(
                    onDragStart = { onDragStart() },
                    onDragEnd = onDragEnd,
                    onDragCancel = onDragEnd,
                    onVerticalDrag = { change, amount ->
                        change.consume()
                        onDrag(amount)
                    },
                )
            }
            Box(handle.size(Sizes.touch), contentAlignment = Alignment.Center) {
                Icon(Icons.DragHandle, contentDescription = null, tint = palette.inkFaint, modifier = Modifier.size(Sizes.glyph))
            }
        },
        trailingControl = {
            Box {
                RowIconButton(Icons.More, stringResource(R.string.block_more, block.name)) { menu = true }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, shape = MaterialTheme.shapes.medium) {
                    onTakeUpdate?.let { MenuItem(takeUpdate, Icons.Refresh) { menu = false; it() } }
                    onKeepOwn?.let { MenuItem(keepOwn, Icons.Check) { menu = false; it() } }
                    MenuItem(toggle, block.toggleIcon) { menu = false; onToggle() }
                    MenuItem(rename, Icons.Edit) { menu = false; onRename() }
                    MenuItem(duplicate, Icons.Copy) { menu = false; onDuplicate() }
                    MenuItem(stringResource(R.string.block_export), Icons.Download) { menu = false; onExport() }
                    MenuItem(stringResource(R.string.block_share), Icons.Share) { menu = false; onShare() }
                    MenuItem(delete, Icons.Delete) { menu = false; onDelete() }
                }
            }
        },
        modifier = Modifier.graphicsLayer {
            if (dragging) {
                shadowElevation = Elevation.lift.toPx()
                this.shape = shape
            }
        },
    )
}

@Composable
private fun MenuItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    DropdownMenuItem(
        text = { Text(text, style = MaterialTheme.typography.bodyLarge) },
        leadingIcon = { Icon(icon, contentDescription = null, modifier = Modifier.size(Sizes.glyph)) },
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = Spacing.textButton),
        modifier = Modifier.heightIn(min = Sizes.menuItem),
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

/** A card is hidden from the dashboard, a style or a script switched off. */
private val Block.toggleLabel: Int
    get() = when {
        kind == BlockKind.MODULE -> if (enabled) R.string.module_hide else R.string.module_show
        else -> if (enabled) R.string.block_turn_off else R.string.block_turn_on
    }

private val Block.toggleIcon: ImageVector
    get() = when {
        kind == BlockKind.MODULE -> if (enabled) Icons.Hide else Icons.Show
        else -> if (enabled) Icons.TurnOff else Icons.TurnOn
    }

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
