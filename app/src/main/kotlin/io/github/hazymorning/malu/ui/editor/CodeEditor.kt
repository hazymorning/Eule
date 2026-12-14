package io.github.hazymorning.malu.ui.editor

import android.os.SystemClock
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.theme.CodeStyle
import io.github.hazymorning.malu.ui.theme.MaluTheme

/** A draft and its undo history: typing within a word is one step; a pause or a space starts the next. */
@Stable
class EditorState(text: String, selection: TextRange, private val clock: () -> Long = SystemClock::uptimeMillis) {
    var value by mutableStateOf(TextFieldValue(text, selection))
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val past = ArrayDeque<TextFieldValue>()
    private val future = ArrayDeque<TextFieldValue>()
    private var pastLength = 0L
    private var lastChange = 0L

    val text: String get() = value.text

    fun change(next: TextFieldValue) {
        val previous = value
        if (next.text == previous.text) {
            value = next
            return
        }
        val adjusted = indentNewLine(previous, next)
        val now = clock()
        if (now - lastChange > GROUP_TIME || !continuesTyping(previous, adjusted)) keep(previous)
        future.clear()
        lastChange = now
        value = adjusted
        refresh()
    }

    /** Replaces [start]..[end] with [insert] as an undo step of its own, with the cursor [caret] characters into it. */
    fun replace(start: Int, end: Int, insert: String, caret: Int = insert.length) {
        val current = value.text
        val from = start.coerceIn(0, current.length)
        val to = end.coerceIn(from, current.length)
        lastChange = 0L
        change(TextFieldValue(current.replaceRange(from, to, insert), TextRange(from + caret)))
        lastChange = 0L
    }

    fun insert(text: String, caret: Int = text.length) = replace(value.selection.min, value.selection.max, text, caret)

    fun select(start: Int, end: Int) {
        value = value.copy(selection = TextRange(start.coerceIn(0, value.text.length), end.coerceIn(0, value.text.length)))
    }

    fun undo() {
        val previous = past.removeLastOrNull() ?: return
        pastLength -= previous.text.length
        future.addLast(value)
        value = previous
        lastChange = 0L
        refresh()
    }

    fun redo() {
        val next = future.removeLastOrNull() ?: return
        keep(value)
        value = next
        lastChange = 0L
        refresh()
    }

    private fun refresh() {
        canUndo = past.isNotEmpty()
        canRedo = future.isNotEmpty()
    }

    // Each step is a whole copy of the text, so a long draft keeps fewer of them; the last one always stays.
    private fun keep(step: TextFieldValue) {
        past.addLast(step)
        pastLength += step.text.length
        while (past.size > LIMIT || (past.size > 1 && pastLength > MAX_LENGTH)) pastLength -= past.removeFirst().text.length
    }

    private fun continuesTyping(previous: TextFieldValue, next: TextFieldValue): Boolean {
        val delta = next.text.length - previous.text.length
        if (delta != 1 && delta != -1) return false
        val at = if (delta == 1) next.selection.start - 1 else next.selection.start
        if (at < 0) return false
        if (delta == 1) {
            val typed = next.text.getOrNull(at) ?: return false
            return !typed.isWhitespace() && previous.text.regionMatches(0, next.text, 0, at)
        }
        return previous.text.regionMatches(0, next.text, 0, at) &&
            previous.text.regionMatches(at + 1, next.text, at, next.text.length - at)
    }

    /** A new line keeps the indent of the last one, one level deeper after an opening bracket or tag. */
    private fun indentNewLine(previous: TextFieldValue, next: TextFieldValue): TextFieldValue {
        if (next.text.length != previous.text.length + 1 || !next.selection.collapsed) return next
        val at = next.selection.start - 1
        if (at < 0 || next.text[at] != '\n' || !previous.text.regionMatches(0, next.text, 0, at)) return next
        val lineStart = previous.text.lastIndexOf('\n', at - 1) + 1
        val indent = previous.text.substring(lineStart, at).takeWhile { it == ' ' || it == '\t' }
        val last = previous.text.substring(lineStart, at).trimEnd().lastOrNull()
        val extra = if (last == '{' || last == '(' || last == '[' || (last == '>' && opensTag(previous.text.substring(lineStart, at)))) "  " else ""
        val added = indent + extra
        if (added.isEmpty()) return next
        val text = next.text.substring(0, at + 1) + added + next.text.substring(at + 1)
        return TextFieldValue(text, TextRange(at + 1 + added.length))
    }

    private fun opensTag(line: String): Boolean {
        val open = line.lastIndexOf('<')
        return open >= 0 && line.getOrNull(open + 1)?.isLetter() == true && !line.trimEnd().endsWith("/>") &&
            !line.substring(open).contains("</")
    }

    private companion object {
        const val GROUP_TIME = 1_000L
        const val LIMIT = 300
        const val MAX_LENGTH = 4_000_000L
    }
}

// The state-based text field cannot color spans; highlighting needs the value-based one.
@Suppress("DEPRECATION")
@Composable
fun CodeEditor(
    state: EditorState,
    kind: BlockKind,
    problems: List<Diagnostic>,
    scroll: ScrollState,
    focusRequester: FocusRequester,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = MaluTheme.palette
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = GUTTER_LABELS)
    var layout by remember { mutableStateOf<EditorLayout?>(null) }
    val text = state.value.text
    val spans = remember(kind, text) { Highlighter.spans(kind, text) }
    val visible = problems.filter { it.start >= 0 }
    val transformation = remember(text, spans, visible, palette) {
        val annotated = Highlighter.annotate(text, spans, visible, palette)
        VisualTransformation { TransformedText(annotated, OffsetMapping.Identity) }
    }
    val lines = remember(text) { text.count { it == '\n' } + 1 }
    val digits = lines.toString().length.coerceAtLeast(2)
    val gutterStyle = CodeStyle.copy(color = palette.inkFaint)
    // The numbers stand right-aligned in the gutter, which keeps its room before them and towards the code.
    val numbers = with(density) { measurer.measure("0".repeat(digits), gutterStyle).size.width.toDp() }
    val before = Spacing.gutter
    val gap = Spacing.gutterGap
    val gutterWidth = numbers + before + gap

    Box(
        modifier
            .verticalScroll(scroll)
            .drawBehind {
                val tops = layout?.tops ?: return@drawBehind
                val right = gutterWidth.toPx() - gap.toPx()
                val top = Spacing.codeTop.toPx()
                val first = scroll.value - top
                val last = scroll.value + scroll.viewportSize.toFloat()
                for (index in tops.indices) {
                    val y = tops[index]
                    if (y + top < first - 64f) continue
                    if (y > last) break
                    val label = measurer.measure((index + 1).toString(), gutterStyle)
                    drawText(label, topLeft = Offset(right - label.size.width, top + y))
                }
            },
    ) {
        BasicTextField(
            value = state.value,
            onValueChange = state::change,
            textStyle = CodeStyle.copy(color = palette.ink),
            cursorBrush = SolidColor(palette.accent),
            visualTransformation = transformation,
            onTextLayout = { layout = EditorLayout(it) },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = gutterWidth, end = Spacing.codeEnd, top = Spacing.codeTop, bottom = Spacing.codeBottom)
                // The placeholders' background, drawn before the field draws its selection and text over it.
                .drawBehind { layout?.placeholderBackgrounds?.forEach { drawPath(it, palette.accentSoft) } }
                .focusRequester(focusRequester)
                .testTag("code")
                .onPreviewKeyEvent { event ->
                    if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
                    when {
                        event.isCtrlPressed && event.key == Key.Z -> {
                            if (event.isShiftPressed) state.redo() else state.undo()
                            true
                        }
                        event.isCtrlPressed && event.key == Key.Y -> {
                            state.redo()
                            true
                        }
                        event.key == Key.Tab && !event.isShiftPressed -> {
                            state.insert("  ")
                            true
                        }
                        else -> false
                    }
                },
            decorationBox = { field ->
                Box {
                    if (text.isEmpty()) Text(placeholder, style = CodeStyle, color = palette.inkFaint)
                    field()
                }
            },
        )
    }
}

/** Line tops and placeholder outlines of a layout, worked out once rather than on every frame of a scroll. */
private class EditorLayout(layout: TextLayoutResult) {
    val tops: FloatArray
    val placeholderBackgrounds: List<Path>

    init {
        val text = layout.layoutInput.text
        val starts = buildList {
            add(0)
            text.forEachIndexed { index, c -> if (c == '\n') add(index + 1) }
        }
        tops = FloatArray(starts.size) { layout.getLineTop(layout.getLineForOffset(starts[it])) }
        placeholderBackgrounds = text.getStringAnnotations(Highlighter.PLACEHOLDER_BACKGROUND, 0, text.length)
            .map { layout.getPathForRange(it.start, it.end) }
    }
}

// The default keeps 8 measured texts, fewer than the line numbers on a screen.
private const val GUTTER_LABELS = 64
