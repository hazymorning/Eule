package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.text.TextRange
import io.github.hazymorning.malu.web.PageProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewDiagnosticTest {
    @Test
    fun aScriptErrorInTheDraftShowsAtItsLineAsOneShortLine() {
        val detail = "Your login has expired.\n\n\nOpen Settings and sign in again " + "right now ".repeat(100_000)
        val shown = previewDiagnostic(PageProblem("script", detail, script = "draft-1", line = 3), "draft-1") { "" }
        assertEquals(Issue.SCRIPT_ERROR, shown.issue)
        assertEquals(3, shown.line)
        assertNull(shown.range)
        assertTrue(shown.argument, shown.argument.startsWith("Your login has expired. Open Settings and sign in again"))
        assertFalse(shown.argument.contains('\n'))
        assertTrue(shown.argument.length.toString(), shown.argument.length <= 100)
    }

    @Test
    fun anythingElseAsTheAppWordsIt() {
        val elsewhere = previewDiagnostic(PageProblem("script", "boom", script = "clock", line = 3), "draft-1") {
            "Dashboard: Script error: ${it.detail}"
        }
        assertEquals(Issue.PAGE_PROBLEM, elsewhere.issue)
        assertEquals("Dashboard: Script error: boom", elsewhere.argument)
        assertNull(elsewhere.line)
        assertNull(elsewhere.range)
    }

    @Test
    fun aProblemIsFoundAtItsRangeOrAcrossItsLine() {
        val text = "const a = 1;\nconst b = 2;\nboom();\n"
        val script = Diagnostic(Severity.ERROR, Issue.SCRIPT_ERROR, "boom", line = 3)
        assertEquals(3, script.lineIn(text))
        assertEquals(TextRange(text.indexOf("boom"), text.indexOf("boom") + "boom();".length), script.rangeIn(text))
        assertEquals(TextRange(text.length), script.copy(line = 9).rangeIn(text))
        val at = text.indexOf("b =")
        val lint = Diagnostic(Severity.ERROR, Issue.UNKNOWN_ENTITY, "b", range = TextRange(at, at + 1))
        assertEquals(2, lint.lineIn(text))
        assertEquals(lint.range, lint.rangeIn(text))
        assertEquals(TextRange(5), lint.rangeIn("const"))
        val page = Diagnostic(Severity.ERROR, Issue.PAGE_PROBLEM, "boom")
        assertNull(page.lineIn(text))
        assertNull(page.rangeIn(text))
    }
}
