package io.github.hazymorning.balm.ui.editor

import io.github.hazymorning.balm.data.BlockKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsSyntaxTest {
    private fun braceIssues(script: String) =
        Lint.check(BlockKind.SCRIPT, script, null).filter { it.issue == Issue.BRACE_UNCLOSED || it.issue == Issue.BRACE_UNEXPECTED }

    @Test
    fun regularExpressionsHoldNoBracketsQuotesOrComments() {
        val script = """
            (() => {
              const throughApp = (url) => (/^http:\/\//i.test(url) ? `/image?url=${'$'}{encodeURIComponent(url)}` : url);
              const esc = (text) => String(text ?? "").replace(/[&<>"']/g, (char) => `&#${'$'}{char.charCodeAt(0)};`);
              const split = (line) => line.split(/[(\[]/);
              function first(list) { return /\d+/.exec(list)?.[0]; }
            })();
        """.trimIndent()
        assertEquals(emptyList<Diagnostic>(), braceIssues(script))
    }

    @Test
    fun aSlashAfterAValueDivides() {
        assertEquals(emptyList<Diagnostic>(), braceIssues("const half = (a + b) / 2; const share = done / all; const ratio = list[0] / 3;"))
        assertTrue(braceIssues("const broken = (a + b / 2;").any { it.issue == Issue.BRACE_UNCLOSED })
    }

    @Test
    fun aRegularExpressionIsColoredAsOneString() {
        val script = """const quotes = /["']/g;"""
        val regex = script.indexOf('/')
        assertTrue(Highlighter.spans(BlockKind.SCRIPT, script).contains(Span(regex, script.indexOf(';'), Token.STRING)))
    }
}
