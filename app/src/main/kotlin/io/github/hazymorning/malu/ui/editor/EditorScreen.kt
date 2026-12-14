package io.github.hazymorning.malu.ui.editor

import android.content.res.Resources
import android.os.Build
import android.os.SystemClock
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconToggleButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.DiscardDialog
import io.github.hazymorning.malu.ui.SaveBar
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.blocks.NameDialog
import io.github.hazymorning.malu.ui.dashboard.fromPage
import io.github.hazymorning.malu.ui.dashboard.rememberProblemText
import io.github.hazymorning.malu.ui.settings.copyToClipboard
import io.github.hazymorning.malu.ui.settings.singular
import io.github.hazymorning.malu.ui.theme.CodeStyle
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.web.EntityRefs
import io.github.hazymorning.malu.web.PageBuilder
import io.github.hazymorning.malu.web.PageFonts
import io.github.hazymorning.malu.web.PageHost
import io.github.hazymorning.malu.web.PageProblem
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun EditorScreen(graph: AppGraph, id: String, onBack: () -> Unit) {
    val ready by graph.ready.collectAsStateWithLifecycle()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val block = library[id]
    when {
        !ready -> StateMessage(
            title = stringResource(R.string.library_loading),
            loading = true,
        )
        block == null -> StateMessage(
            title = stringResource(R.string.editor_missing),
            message = stringResource(R.string.editor_missing_message),
            icon = Icons.Warning,
            action = stringResource(R.string.action_back) to onBack,
        )
        else -> key(id) { Editor(graph, block, onBack) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Editor(graph: AppGraph, initial: Block, onBack: () -> Unit) {
    val id = initial.id
    val kind = initial.kind
    val palette = MaluTheme.palette
    val resources = LocalResources.current
    val context = LocalContext.current
    var selectionStart by rememberSaveable { mutableIntStateOf(0) }
    var selectionEnd by rememberSaveable { mutableIntStateOf(0) }
    val state = remember {
        val start = graph.drafts.get(id) ?: initial.content
        EditorState(start, TextRange(selectionStart, selectionEnd).coerceTo(start))
    }
    val text = state.value.text
    val catalog by graph.catalog.catalog.collectAsStateWithLifecycle()
    val library by graph.library.library.collectAsStateWithLifecycle()
    val name = library[id]?.name ?: initial.name
    val saved = library[id]?.content ?: initial.content
    val dirty = text != saved
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (dirty) confirmDiscard = true else onBack() }
    BackHandler(enabled = dirty) { confirmDiscard = true }
    var showPreview by rememberSaveable { mutableStateOf(true) }
    var renaming by rememberSaveable { mutableStateOf(false) }
    var renameText by rememberSaveable { mutableStateOf(name) }
    var problemsOpen by rememberSaveable { mutableStateOf(false) }
    var lint by remember { mutableStateOf(emptyList<Diagnostic>()) }
    val runtime = remember { mutableStateListOf<Diagnostic>() }
    val focus = remember { FocusRequester() }
    val scroll = rememberScrollState()

    LaunchedEffect(state.value.selection) {
        selectionStart = state.value.selection.start
        selectionEnd = state.value.selection.end
    }
    // Until saved, a change waits on disk as a draft, so that the end of the process does not lose it.
    LaunchedEffect(text, saved) {
        delay(DRAFT_DELAY)
        withContext(Dispatchers.IO) { if (text != saved) graph.drafts.put(id, text) else graph.drafts.remove(id) }
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        val unsaved = state.text.takeIf { it != saved }
        graph.scope.launch(Dispatchers.IO) { if (unsaved != null) graph.drafts.put(id, unsaved) }
    }
    DisposableEffect(Unit) {
        onDispose { graph.following.closeDraft(DRAFT) }
    }
    fun save() {
        graph.library.setContent(id, state.text)
        graph.scope.launch(Dispatchers.IO) { graph.drafts.remove(id) }
    }
    LaunchedEffect(text, catalog) {
        delay(LINT_DELAY)
        val (found, refs) = withContext(Dispatchers.Default) {
            Lint.check(kind, text, catalog) to when (kind) {
                BlockKind.MODULE -> EntityRefs.inModule(text, catalog)
                BlockKind.SCRIPT -> EntityRefs.inScript(text, catalog)
                BlockKind.STYLE -> emptySet()
            }
        }
        lint = found
        graph.following.draft(DRAFT, refs)
    }
    LaunchedEffect(Unit) {
        val now = SystemClock.elapsedRealtime()
        val asked = catalogAsked
        if (graph.catalog.catalog.value == null || asked == null || now - asked > CATALOG_AGE) {
            catalogAsked = now
            graph.catalog.refreshInBackground()
        }
    }

    val problems = lint + runtime
    val selection = state.value.selection
    val suggestions by produceState(emptyList<Suggestion>(), text, selection, catalog) {
        value = if (selection.collapsed) {
            withContext(Dispatchers.Default) { Completion.suggest(kind, text, selection.start, catalog) }
        } else {
            emptyList()
        }
    }
    val host = rememberPreviewHost(graph, id) { problem ->
        if (runtime.size < MAX_RUNTIME_PROBLEMS && runtime.none { it.argument == problem.argument }) runtime += problem
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Row(
            Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = Spacing.edge, vertical = Spacing.aroundBar)
                .heightIn(min = Sizes.bar),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = leave) { Icon(Icons.Back, contentDescription = stringResource(R.string.action_back)) }
            Column(
                Modifier
                    .weight(1f)
                    .clickable(onClickLabel = stringResource(R.string.block_rename)) {
                        renameText = name
                        renaming = true
                    }
                    .padding(horizontal = Spacing.afterControl, vertical = Spacing.reach),
            ) {
                Text(name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(stringResource(kind.singular), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
            }
            IconButton(
                onClick = {
                    // From Android 13 on, the system confirms a copy itself.
                    val copied = copyToClipboard(context, name, text)
                    if (!copied || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                        val said = if (copied) R.string.editor_copied else R.string.copy_failed
                        Toast.makeText(context, said, Toast.LENGTH_SHORT).show()
                    }
                },
            ) {
                Icon(Icons.Copy, contentDescription = stringResource(R.string.editor_copy))
            }
            IconButton(onClick = state::undo, enabled = state.canUndo) {
                Icon(Icons.Undo, contentDescription = stringResource(R.string.editor_undo))
            }
            IconButton(onClick = state::redo, enabled = state.canRedo) {
                Icon(Icons.Redo, contentDescription = stringResource(R.string.editor_redo))
            }
            IconToggleButton(checked = showPreview, onCheckedChange = { showPreview = it }) {
                Icon(
                    Icons.Preview,
                    contentDescription = stringResource(R.string.editor_preview),
                    tint = if (showPreview) palette.accent else palette.inkFaint,
                )
            }
        }

        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val wide = maxWidth > Sizes.sideBySide
            val previewHeight = maxHeight * PREVIEW_SHARE
            val code: @Composable (Modifier) -> Unit = { modifier ->
                Surface(modifier, shape = MaterialTheme.shapes.large, color = palette.surface, shadowElevation = palette.cardElevation) {
                    CodeEditor(
                        state = state,
                        kind = kind,
                        problems = problems,
                        scroll = scroll,
                        focusRequester = focus,
                        placeholder = stringResource(kind.placeholder),
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            val preview: @Composable (Modifier) -> Unit = { modifier ->
                Preview(graph, host, initial.copy(content = text, name = name), modifier)
            }
            if (wide) {
                Row(
                    Modifier.fillMaxSize().padding(horizontal = Spacing.edge),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.sibling),
                ) {
                    code(Modifier.weight(1f).fillMaxHeight())
                    if (showPreview) preview(Modifier.weight(1f).fillMaxHeight())
                }
            } else {
                // On a phone the keyboard takes half the screen, so the preview steps aside while it is open.
                val typing = WindowInsets.isImeVisible
                Column(Modifier.fillMaxSize().padding(horizontal = Spacing.edge)) {
                    AnimatedVisibility(
                        visible = showPreview && !typing,
                        enter = fadeIn() + expandVertically(),
                        exit = fadeOut() + shrinkVertically(),
                    ) {
                        Column {
                            preview(Modifier.fillMaxWidth().height(previewHeight))
                            Spacer(Modifier.height(Spacing.sibling))
                        }
                    }
                    code(Modifier.fillMaxWidth().weight(1f))
                }
            }
        }

        LaunchedEffect(text) { runtime.removeAll { it.issue == Issue.SCRIPT_ERROR || it.issue == Issue.PAGE_PROBLEM } }
        ProblemBar(
            problems = problems,
            text = text,
            open = problemsOpen,
            onToggle = { problemsOpen = !problemsOpen },
            onPick = { problem ->
                if (problem.start >= 0) {
                    state.select(problem.start, problem.end.coerceAtLeast(problem.start))
                    focus.requestFocus()
                }
            },
            describe = { describe(resources, it) },
        )
        SuggestionBar(
            suggestions = suggestions,
            symbols = Completion.symbols(kind),
            onSuggestion = { tapped ->
                // Worked out away from the main thread, the bar may still show what fit before the last key.
                val current = state.value
                if (current.selection.collapsed) {
                    Completion.suggest(kind, current.text, current.selection.start, catalog)
                        .firstOrNull { it.insert == tapped.insert }
                        ?.let { state.replace(it.start, it.end, it.insert) }
                }
            },
            onSymbol = { symbol ->
                val caret = when {
                    symbol == "{{  }}" -> 3
                    symbol.endsWith("\"\"") -> symbol.length - 1
                    symbol.endsWith("(\"\")") -> symbol.length - 2
                    symbol.endsWith("'{}'") -> symbol.length - 2
                    symbol == "var(--)" -> symbol.length - 1
                    else -> symbol.length
                }
                state.insert(symbol, caret)
            },
        )
        SaveBar(dirty, ::save, Modifier.navigationBarsPadding())
    }

    if (confirmDiscard) {
        DiscardDialog(
            onDiscard = {
                confirmDiscard = false
                graph.scope.launch(Dispatchers.IO) { graph.drafts.remove(id) }
                onBack()
            },
            onKeep = { confirmDiscard = false },
        )
    }

    if (renaming) {
        NameDialog(
            title = stringResource(R.string.block_rename),
            confirm = stringResource(R.string.action_rename),
            initial = renameText,
            onConfirm = { name ->
                graph.library.rename(id, name)
                renaming = false
            },
            onDismiss = { renaming = false },
        )
    }
}

/** The preview's page, kept while the editor is open: on a phone the preview leaves while the keyboard is up. */
@Composable
private fun rememberPreviewHost(graph: AppGraph, id: String, onProblem: (Diagnostic) -> Unit): PageHost? {
    val context = LocalContext.current
    val problem by rememberUpdatedState(onProblem)
    val describe = rememberProblemText()
    var generation by remember { mutableIntStateOf(0) }
    val scope = remember(generation) { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    val host = remember(generation) {
        PageHost.create(context, graph, scope, object : PageHost.Listener {
            override fun onProblem(problem: PageProblem) {
                problem(previewDiagnostic(problem, id, describe))
            }

            override fun onGone() {
                generation += 1
            }
        })
    }
    DisposableEffect(host) {
        onDispose {
            scope.cancel()
            host?.destroy()
        }
    }
    return host
}

/**
 * What the editor shows of a [problem] the preview of block [id] reported: a script error in the draft at its line,
 * anything else as [describe] words it. The page names the error's source, line and text itself, so its text stays one
 * short line there too.
 */
internal fun previewDiagnostic(problem: PageProblem, id: String, describe: (PageProblem) -> String): Diagnostic {
    val line = problem.line
    val inDraft = problem.source?.contains("${PageBuilder.SCRIPT_PATH}$id.js") == true
    return if (problem.code == "script" && inDraft && line > 0) {
        Diagnostic(-line, -line, Severity.ERROR, Issue.SCRIPT_ERROR, fromPage(problem.detail))
    } else {
        Diagnostic(-1, -1, Severity.ERROR, Issue.PAGE_PROBLEM, describe(problem))
    }
}

@Composable
private fun Preview(graph: AppGraph, host: PageHost?, draft: Block, modifier: Modifier) {
    val palette = MaluTheme.palette
    val language = LocalConfiguration.current.locales[0].toLanguageTag()
    val fonts by graph.fonts.fonts.collectAsStateWithLifecycle()
    val font = graph.settings.settings.collectAsStateWithLifecycle().value.dashboardFont
    LaunchedEffect(host, draft, language, fonts, font) {
        delay(PREVIEW_DELAY)
        if (host == null) return@LaunchedEffect
        val library = graph.library.library.value
        val snapshot = graph.entities.snapshot.value
        val page = withContext(Dispatchers.Default) {
            PageBuilder.preview(library, draft, snapshot, language, PageFonts(fonts, font))
        }
        host.show(page)
    }
    val description = stringResource(R.string.editor_preview)
    Surface(modifier, shape = MaterialTheme.shapes.large, color = palette.canvas, shadowElevation = palette.cardElevation) {
        if (host == null) {
            StateMessage(
                title = stringResource(R.string.webview_missing_title),
                message = stringResource(R.string.webview_missing_message),
                icon = Icons.Warning,
            )
        } else {
            key(host) {
                AndroidView(
                    factory = {
                        host.webView.apply {
                            (parent as? ViewGroup)?.removeView(this)
                            layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                        }
                    },
                    modifier = Modifier.fillMaxSize().semantics { contentDescription = description },
                )
            }
        }
    }
}

@Composable
private fun ProblemBar(
    problems: List<Diagnostic>,
    text: String,
    open: Boolean,
    onToggle: () -> Unit,
    onPick: (Diagnostic) -> Unit,
    describe: (Diagnostic) -> String,
) {
    if (problems.isEmpty()) return
    val palette = MaluTheme.palette
    val errors = problems.count { it.severity == Severity.ERROR }
    Column(Modifier.fillMaxWidth().padding(horizontal = Spacing.edge).padding(top = Spacing.sibling)) {
        Surface(
            onClick = onToggle,
            shape = MaterialTheme.shapes.medium,
            color = if (errors > 0) palette.dangerSoft else palette.sunken,
            contentColor = if (errors > 0) palette.onDangerSoft else palette.ink,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                Modifier.padding(horizontal = Spacing.inset, vertical = Spacing.row),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
            ) {
                Icon(Icons.Warning, contentDescription = null, modifier = Modifier.size(Sizes.glyphSmall))
                Text(
                    pluralStringResource(R.plurals.editor_problems, problems.size, problems.size),
                    style = MaterialTheme.typography.labelLarge,
                    modifier = Modifier.weight(1f),
                )
                Icon(if (open) Icons.MoveDown else Icons.MoveUp, contentDescription = null, modifier = Modifier.size(Sizes.glyphSmall))
            }
        }
        AnimatedVisibility(open) {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = Sizes.problems)) {
                items(problems) { problem ->
                    val line = lineOf(text, problem)
                    // The message first, where it is read; its line under it, as every row's second line.
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clickable { onPick(problem.located(text)) }
                            .padding(horizontal = Spacing.inset, vertical = Spacing.row),
                        verticalArrangement = Arrangement.spacedBy(Spacing.line),
                    ) {
                        Text(
                            describe(problem),
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (problem.severity == Severity.ERROR) palette.danger else palette.warning,
                        )
                        if (line > 0) {
                            Text(
                                stringResource(R.string.editor_line, line),
                                style = MaterialTheme.typography.bodyMedium,
                                color = palette.inkFaint,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SuggestionBar(
    suggestions: List<Suggestion>,
    symbols: List<String>,
    onSuggestion: (Suggestion) -> Unit,
    onSymbol: (String) -> Unit,
) {
    val palette = MaluTheme.palette
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = Spacing.edge, vertical = Spacing.aroundBar),
        horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (suggestions.isNotEmpty()) {
            suggestions.forEach { suggestion ->
                Surface(
                    onClick = { onSuggestion(suggestion) },
                    shape = CircleShape,
                    color = palette.accentSoft,
                    contentColor = palette.onAccentSoft,
                    modifier = Modifier.heightIn(min = Sizes.touch),
                ) {
                    Column(
                        Modifier.padding(horizontal = Spacing.textButton, vertical = Spacing.line),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(suggestion.label, style = CodeStyle, maxLines = 1)
                        suggestion.detail?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall, color = palette.inkMuted, maxLines = 1)
                        }
                    }
                }
            }
        } else {
            symbols.forEach { symbol ->
                Surface(
                    onClick = { onSymbol(symbol) },
                    shape = CircleShape,
                    color = palette.sunken,
                    modifier = Modifier.heightIn(min = Sizes.touch).widthIn(min = Sizes.touch),
                ) {
                    Box(Modifier.padding(horizontal = Spacing.textButton, vertical = Spacing.line), contentAlignment = Alignment.Center) {
                        Text(symbol, style = CodeStyle)
                    }
                }
            }
        }
    }
}

/** A problem known only by its line, kept as a negative start, gets that line's range. */
private fun Diagnostic.located(text: String): Diagnostic {
    if (start >= 0 || start == -1) return this
    val line = -start
    var offset = 0
    repeat(line - 1) { offset = text.indexOf('\n', offset).let { if (it < 0) text.length else it + 1 } }
    val end = text.indexOf('\n', offset).let { if (it < 0) text.length else it }
    return copy(start = offset, end = end)
}

private fun lineOf(text: String, problem: Diagnostic): Int = when {
    problem.start >= 0 -> text.substring(0, problem.start.coerceAtMost(text.length)).count { it == '\n' } + 1
    problem.start < -1 -> -problem.start
    else -> 0
}

private fun describe(resources: Resources, problem: Diagnostic): String {
    val argument = problem.argument
    return when (problem.issue) {
        Issue.PLACEHOLDER_OPEN -> resources.getString(R.string.lint_placeholder_open)
        Issue.PLACEHOLDER_SHAPE -> resources.getString(R.string.lint_placeholder_shape, argument)
        Issue.UNKNOWN_ENTITY -> resources.getString(R.string.lint_unknown_entity, argument)
        Issue.UNKNOWN_ATTRIBUTE -> resources.getString(
            R.string.lint_unknown_attribute, argument.substringBefore('|'), argument.substringAfter('|'),
        )
        Issue.ENTITY_SHAPE -> resources.getString(R.string.lint_entity_shape, argument)
        Issue.ACTION_SHAPE -> if (argument.isBlank()) {
            resources.getString(R.string.problem_action_empty)
        } else {
            resources.getString(R.string.lint_action_shape, argument)
        }
        Issue.UNKNOWN_ACTION -> resources.getString(R.string.lint_unknown_action, argument)
        Issue.PARAMS_JSON -> resources.getString(R.string.lint_params_json, argument)
        Issue.PARAMS_OBJECT -> resources.getString(R.string.lint_params_object)
        Issue.TAG_UNCLOSED -> resources.getString(R.string.lint_tag_unclosed, argument)
        Issue.TAG_UNEXPECTED -> resources.getString(R.string.lint_tag_unexpected, argument)
        Issue.BRACE_UNCLOSED -> resources.getString(R.string.lint_brace_unclosed, argument)
        Issue.BRACE_UNEXPECTED -> resources.getString(R.string.lint_brace_unexpected, argument)
        Issue.COMMENT_OPEN -> resources.getString(R.string.lint_comment_open)
        Issue.PLACEHOLDER_IN_STYLE -> resources.getString(R.string.lint_placeholder_in_style)
        Issue.SCRIPT_ERROR -> resources.getString(R.string.lint_script_error, argument)
        Issue.PAGE_PROBLEM -> argument
    }
}

private fun TextRange.coerceTo(text: String) = TextRange(start.coerceIn(0, text.length), end.coerceIn(0, text.length))

private val BlockKind.placeholder: Int
    get() = when (this) {
        BlockKind.STYLE -> R.string.editor_placeholder_style
        BlockKind.MODULE -> R.string.editor_placeholder_module
        BlockKind.SCRIPT -> R.string.editor_placeholder_script
    }

/** When an editor last asked for the server's catalog; one opened soon after another does not ask again. */
private var catalogAsked: Long? = null

private const val DRAFT = "editor"
private const val DRAFT_DELAY = 300L
private const val LINT_DELAY = 250L
private const val PREVIEW_DELAY = 450L
private const val CATALOG_AGE = 60_000L
private const val MAX_RUNTIME_PROBLEMS = 20
private const val PREVIEW_SHARE = 0.42f
