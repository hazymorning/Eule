package io.github.hazymorning.balm.ui.editor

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
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.CodeStyle

/** The text of a draft with its own undo history: typing within a word is one step, a pause or a space starts the next. */
@Stable
class EditorState(text: String, selection: TextRange) {
    var value by mutableStateOf(TextFieldValue(text, selection))
        private set
    var canUndo by mutableStateOf(false)
        private set
    var canRedo by mutableStateOf(false)
        private set

    private val past = ArrayDeque<TextFieldValue>()
    private val future = ArrayDeque<TextFieldValue>()
    private var lastChange = 0L

    val text: String get() = value.text

    fun change(next: TextFieldValue) {
        val previous = value
        if (next.text == previous.text) {
            value = next
            return
        }
        val adjusted = indentNewLine(previous, next)
        val now = SystemClock.uptimeMillis()
        if (now - lastChange > GROUP_TIME || !continuesTyping(previous, adjusted)) {
            past.addLast(previous)
            if (past.size > LIMIT) past.removeFirst()
        }
        future.clear()
        lastChange = now
        value = adjusted
        refresh()
    }

    /** Puts [insert] in place of [start]..[end] and the cursor [caret] characters into it. */
    fun replace(start: Int, end: Int, insert: String, caret: Int = insert.length) {
        val current = value.text
        val from = start.coerceIn(0, current.length)
        val to = end.coerceIn(from, current.length)
        lastChange = 0L
        change(TextFieldValue(current.replaceRange(from, to, insert), TextRange(from + caret)))
        lastChange = 0L
    }

    fun insert(text: String, caret: Int = text.length) = replace(value.selection.min, value.selection.max, text, caret)

    fun select(start: Int, end: Int = start) {
        value = value.copy(selection = TextRange(start.coerceIn(0, value.text.length), end.coerceIn(0, value.text.length)))
    }

    fun undo() {
        val previous = past.removeLastOrNull() ?: return
        future.addLast(value)
        value = previous
        lastChange = 0L
        refresh()
    }

    fun redo() {
        val next = future.removeLastOrNull() ?: return
        past.addLast(value)
        value = next
        lastChange = 0L
        refresh()
    }

    private fun refresh() {
        canUndo = past.isNotEmpty()
        canRedo = future.isNotEmpty()
    }

    private fun continuesTyping(previous: TextFieldValue, next: TextFieldValue): Boolean {
        val delta = next.text.length - previous.text.length
        if (delta != 1 && delta != -1) return false
        val at = if (delta == 1) next.selection.start - 1 else next.selection.start
        if (at < 0) return false
        if (delta == 1) {
            val typed = next.text.getOrNull(at) ?: return false
            return !typed.isWhitespace() && previous.text.substring(0, at) == next.text.substring(0, at)
        }
        return previous.text.removeRange(at, at + 1) == next.text
    }

    /** A new line starts where the last one did, one step further after an opening bracket or tag. */
    private fun indentNewLine(previous: TextFieldValue, next: TextFieldValue): TextFieldValue {
        if (next.text.length != previous.text.length + 1 || !next.selection.collapsed) return next
        val at = next.selection.start - 1
        if (at < 0 || next.text[at] != '\n' || previous.text.substring(0, at) != next.text.substring(0, at)) return next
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
    }
}

/** A code field with line numbers, colors and underlined problems; it grows with its text inside [scroll]. */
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
    val palette = BalmTheme.palette
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val text = state.value.text
    val spans = remember(kind, text) { Highlighter.spans(kind, text) }
    val visible = problems.filter { it.start >= 0 }
    val transformation = remember(text, spans, visible, palette) {
        val annotated = Highlighter.annotate(text, spans, visible, palette)
        VisualTransformation { TransformedText(annotated, OffsetMapping.Identity) }
    }
    val lineStarts = remember(text) {
        buildList {
            add(0)
            text.forEachIndexed { index, c -> if (c == '\n') add(index + 1) }
        }
    }
    val digits = lineStarts.size.toString().length.coerceAtLeast(2)
    val gutterStyle = CodeStyle.copy(color = palette.inkFaint)
    val gutterWidth = with(density) { (measurer.measure("0".repeat(digits), gutterStyle).size.width.toDp()) } + 20.dp

    Box(
        modifier
            .verticalScroll(scroll)
            .drawBehind {
                val result = layout ?: return@drawBehind
                val right = gutterWidth.toPx() - 12.dp.toPx()
                val top = 12.dp.toPx()
                val first = scroll.value - top
                val last = scroll.value + scroll.viewportSize.toFloat()
                lineStarts.forEachIndexed { index, offset ->
                    if (offset > result.layoutInput.text.length) return@forEachIndexed
                    val y = result.getLineTop(result.getLineForOffset(offset))
                    // Only the numbers on screen are drawn.
                    if (y + top < first - 64f || y > last) return@forEachIndexed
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
            onTextLayout = { layout = it },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = gutterWidth, end = 16.dp, top = 12.dp, bottom = 48.dp)
                // The soft tone placeholders lie on, drawn before the field draws its selection and text over it.
                .drawBehind {
                    val result = layout ?: return@drawBehind
                    val laid = result.layoutInput.text
                    for (ground in laid.getStringAnnotations(Highlighter.GROUND, 0, laid.length)) {
                        drawPath(result.getPathForRange(ground.start, ground.end), palette.accentSoft)
                    }
                }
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
