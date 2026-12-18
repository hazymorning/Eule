package io.github.hazymorning.malu.ui.editor

import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.toTextFieldBuffer
import androidx.compose.ui.text.TextRange
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CodeInputTest {
    /** Types [typed] at the `|` in [code] as a keyboard does, through [CodeInput]. */
    private fun typing(code: String, typed: String): TextFieldBuffer {
        val at = code.indexOf('|')
        val buffer = TextFieldState(code.removeRange(at, at + 1), TextRange(at)).toTextFieldBuffer()
        buffer.replace(at, at, typed)
        buffer.selection = TextRange(at + typed.length)
        with(CodeInput) { buffer.transformInput() }
        return buffer
    }

    /** Types [typed] at the `|` in [code] and shows the result with `|` at the caret. */
    private fun type(code: String, typed: String): String {
        val buffer = typing(code, typed)
        val text = buffer.asCharSequence().toString()
        val caret = buffer.selection.start
        return text.substring(0, caret) + "|" + text.substring(caret)
    }

    @Test
    fun aNewLineKeepsTheIndentOfTheLastOne() {
        assertEquals("  const a = 1;\n  |", type("  const a = 1;|", "\n"))
        assertEquals("<p>Hi</p>\n|", type("<p>Hi</p>|", "\n"))
        assertEquals("<br/>\n|", type("<br/>|", "\n"))
        assertEquals("    done\n    |}", type("    done|}", "\n"))
    }

    @Test
    fun aNewLineGoesAStepDeeperAfterAnOpeningBracketOrTag() {
        assertEquals("if (on) {\n  |", type("if (on) {|", "\n"))
        assertEquals("  call(\n    |)", type("  call(|)", "\n"))
        assertEquals("list = [ \n  |", type("list = [ |", "\n"))
        assertEquals("<div class=\"row\">\n  |", type("<div class=\"row\">|", "\n"))
    }

    @Test
    fun aNewLineAfterAVoidElementKeepsItsIndent() {
        assertEquals("  <img src=\"a.png\">\n  |", type("  <img src=\"a.png\">|", "\n"))
        assertEquals("<input type=\"checkbox\">\n|", type("<input type=\"checkbox\">|", "\n"))
        assertEquals("<p>Hi<br>\n|", type("<p>Hi<br>|", "\n"))
    }

    @Test
    fun anIndentedNewLineComesAsAReplacementWhichUndoNeverMergesWithTyping() {
        val changes = typing("if (x) {|", "\n").changes
        assertEquals(1, changes.changeCount)
        assertEquals(TextRange(7, 8), changes.getOriginalRange(0))
        assertEquals(TextRange(7, 11), changes.getRange(0))
    }

    @Test
    fun tabTypesTwoSpaces() {
        assertEquals("  |", type("|", "\t"))
        assertEquals("a  |b", type("a|b", "\t"))
    }

    @Test
    fun pastedTextStaysAsItCame() {
        assertEquals("if (on) {\n}|", type("if (on) {|", "\n}"))
        assertEquals("\tx|", type("|", "\tx"))
    }

    @Test
    fun aSymbolTakesThePlaceOfTheSelectionWithTheCaretInsideIt() {
        val state = TextFieldState("<p x>", TextRange(3, 4))
        state.type(Symbol("data-entity=\"", "\""))
        assertEquals("<p data-entity=\"\">", state.text.toString())
        assertEquals(TextRange(16), state.selection)
        state.type(Symbol(";"))
        assertEquals("<p data-entity=\";\">", state.text.toString())
        assertEquals(TextRange(17), state.selection)
        state.undoState.undo()
        state.undoState.undo()
        assertEquals("<p x>", state.text.toString())
        assertFalse(state.undoState.canUndo)
    }
}
