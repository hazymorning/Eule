package io.github.hazymorning.malu.ui.editor

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.OutputTransformation
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.design.Gutter
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.theme.CodeStyle
import io.github.hazymorning.malu.ui.theme.MaluTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.withContext

/** Code with line numbers, colored off the main thread and underlined where [checked] found problems. */
@Composable
fun CodeEditor(
    state: TextFieldState,
    kind: BlockKind,
    checked: Checked,
    scroll: ScrollState,
    focusRequester: FocusRequester,
    placeholder: String,
    modifier: Modifier = Modifier,
) {
    val palette = MaluTheme.palette
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = GUTTER_LABELS)
    val highlighted = remember { mutableStateOf<Highlighted?>(null) }
    val problems = rememberUpdatedState(checked)
    val look = remember(palette) {
        OutputTransformation {
            Highlighter.styles(asCharSequence(), highlighted.value, problems.value, palette) { style, start, end -> addStyle(style, start, end) }
        }
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    val empty by remember(state) { derivedStateOf { state.text.isEmpty() } }
    val digits by remember(state) { derivedStateOf { (state.text.count { it == '\n' } + 1).toString().length.coerceAtLeast(2) } }
    val gutterStyle = CodeStyle.copy(color = palette.inkFaint)
    val gutter = Gutter(with(density) { measurer.measure("0".repeat(digits), gutterStyle).size.width.toDp() })

    LaunchedEffect(state, kind) {
        snapshotFlow { state.text.toString() }.collectLatest { text ->
            if (highlighted.value != null) delay(HIGHLIGHT_DELAY)
            highlighted.value = Highlighted(text, withContext(Dispatchers.Default) { Highlighter.spans(kind, text) })
        }
    }

    Box(
        modifier
            .verticalScroll(scroll)
            .drawWithCache {
                val result = layout
                val labels = result?.let(::lineLabels) ?: IntArray(0)
                val top = Spacing.codeTop.toPx()
                val right = gutter.numbersEnd.toPx()
                onDrawBehind {
                    if (result == null) return@onDrawBehind
                    val bottom = scroll.value + scroll.viewportSize - top
                    var line = result.getLineForVerticalPosition(scroll.value - top)
                    while (line < labels.size && result.getLineTop(line) < bottom) {
                        if (labels[line] > 0) {
                            val label = measurer.measure(labels[line].toString(), gutterStyle)
                            drawText(label, topLeft = Offset(right - label.size.width, top + result.getLineTop(line)))
                        }
                        line++
                    }
                }
            },
    ) {
        BasicTextField(
            state = state,
            textStyle = CodeStyle,
            cursorBrush = SolidColor(palette.accent),
            inputTransformation = CodeInput,
            outputTransformation = look,
            onTextLayout = { layout = it() },
            keyboardOptions = KeyboardOptions(
                capitalization = KeyboardCapitalization.None,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Text,
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = gutter.codeStart, end = Spacing.codeEnd, top = Spacing.codeTop, bottom = Spacing.codeBottom)
                .focusRequester(focusRequester)
                .testTag("code"),
            decorator = { field ->
                Box {
                    if (empty) Text(placeholder, style = CodeStyle, color = palette.inkFaint)
                    field()
                }
            },
        )
    }
}

/** Tab types two spaces, and a new line starts at the indent of the last one, a step deeper after an opening bracket or tag. */
internal object CodeInput : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        if (changes.changeCount != 1) return
        val typed = changes.getRange(0)
        if (typed.length != 1) return
        val at = typed.start
        when (charAt(at)) {
            '\t' -> {
                replace(at, at + 1, INDENT)
                selection = TextRange(at + INDENT.length)
            }
            '\n' -> {
                val indent = indentAfter(asCharSequence(), at)
                if (indent.isEmpty()) return
                // Undo merges typed text into one step and stops only at a bare line break or a replacement, so the line
                // break and its indent replace the character before them.
                replace(at - 1, at + 1, "${charAt(at - 1)}\n$indent")
                selection = TextRange(at + 1 + indent.length)
            }
        }
    }
}

private fun indentAfter(text: CharSequence, at: Int): String {
    val line = text.subSequence(text.lastIndexOf('\n', at - 1) + 1, at)
    val indent = line.takeWhile { it == ' ' || it == '\t' }.toString()
    val last = line.trimEnd().lastOrNull()
    return if (last == '{' || last == '(' || last == '[' || (last == '>' && opensTag(line))) indent + INDENT else indent
}

private fun opensTag(line: CharSequence): Boolean {
    val open = line.lastIndexOf('<')
    if (open < 0 || line.trimEnd().endsWith("/>")) return false
    val name = line.substring(open + 1).takeWhile { it.isLetterOrDigit() || it == '-' }.lowercase()
    return name.firstOrNull()?.isLetter() == true && name !in Syntax.voidElements
}

/** The number of the line of code each visual line starts, or 0 where a long line wraps on. */
private fun lineLabels(layout: TextLayoutResult): IntArray {
    val text = layout.layoutInput.text
    var number = 0
    return IntArray(layout.lineCount) { line ->
        val start = layout.getLineStart(line)
        if (start == 0 || text[start - 1] == '\n') ++number else 0
    }
}

private const val INDENT = "  "
private const val HIGHLIGHT_DELAY = 100L

/** Holds the labels of a screenful of lines, so that scrolling measures only those that come into view. */
private const val GUTTER_LABELS = 64
