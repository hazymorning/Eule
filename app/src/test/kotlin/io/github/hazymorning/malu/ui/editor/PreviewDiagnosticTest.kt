package io.github.hazymorning.malu.ui.editor

import io.github.hazymorning.malu.web.PageBuilder
import io.github.hazymorning.malu.web.PageProblem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PreviewDiagnosticTest {
    private val draft = "${PageBuilder.ORIGIN}${PageBuilder.SCRIPT_PATH}draft-1.js"

    @Test
    fun aScriptErrorInTheDraftShowsAtItsLineAsOneShortLine() {
        // The page names the source, line and text of an error itself, so pasted code may write anything there.
        val detail = "Your login has expired.\n\n\nOpen Settings and sign in again " + "right now ".repeat(100_000)
        val shown = previewDiagnostic(PageProblem("script", detail, source = draft, line = 3), "draft-1") { "" }
        assertEquals(Issue.SCRIPT_ERROR, shown.issue)
        assertEquals(-3, shown.start)
        assertTrue(shown.argument, shown.argument.startsWith("Your login has expired. Open Settings and sign in again"))
        assertFalse(shown.argument.contains('\n'))
        assertTrue(shown.argument.length.toString(), shown.argument.length <= 100)
    }

    @Test
    fun anythingElseAsTheAppWordsIt() {
        val elsewhere = previewDiagnostic(PageProblem("script", "boom", source = "https://example.com/a.js", line = 3), "draft-1") {
            "Dashboard: Script error: ${it.detail}"
        }
        assertEquals(Issue.PAGE_PROBLEM, elsewhere.issue)
        assertEquals("Dashboard: Script error: boom", elsewhere.argument)
    }
}
