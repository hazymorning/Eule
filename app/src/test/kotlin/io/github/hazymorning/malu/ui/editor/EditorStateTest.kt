package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EditorStateTest {
    private var now = 10_000L

    private fun state(text: String = "") = EditorState(text, TextRange(text.length)) { now }

    private fun EditorState.type(c: Char) = change(TextFieldValue(text + c, TextRange(text.length + 1)))

    private fun EditorState.undoAll(): Int {
        var steps = 0
        while (canUndo) {
            undo()
            steps++
        }
        return steps
    }

    @Test
    fun typingWithinAWordIsOneStepAndASpaceStartsTheNext() {
        val state = state()
        for (c in "abc d") state.type(c)
        state.undo()
        assertEquals("abc", state.text)
        state.undo()
        assertEquals("", state.text)
        assertFalse(state.canUndo)
        state.redo()
        state.redo()
        assertEquals("abc d", state.text)
    }

    @Test
    fun aCorrectionWhileTypingStaysInTheStep() {
        val state = state()
        for (c in "abc") state.type(c)
        state.change(TextFieldValue("ab", TextRange(2)))
        state.type('x')
        assertEquals("abx", state.text)
        assertEquals(1, state.undoAll())
        assertEquals("", state.text)
    }

    @Test
    fun aShortDraftKeepsItsLastThreeHundredSteps() {
        val state = state()
        repeat(350) {
            now += 2_000
            state.type('a')
        }
        assertEquals(300, state.undoAll())
        assertEquals("a".repeat(50), state.text)
    }

    @Test
    fun aLongDraftKeepsFewerStepsInTheirOrder() {
        val long = "x".repeat(1_000_000)
        val state = state(long)
        val texts = mutableListOf(long)
        repeat(10) {
            now += 2_000
            state.type('y')
            texts += state.text
        }
        var steps = 0
        while (state.canUndo) {
            state.undo()
            steps++
            assertEquals(texts[texts.lastIndex - steps], state.text)
        }
        assertTrue("$steps steps", steps in 1..9)
    }

    @Test
    fun aDraftLongerThanTheWholeHistoryStillUndoesItsLastStep() {
        val huge = "x".repeat(5_000_000)
        val state = state(huge)
        now += 2_000
        state.type('y')
        now += 2_000
        state.type('z')
        assertEquals(1, state.undoAll())
        assertEquals(huge + "y", state.text)
    }
}
