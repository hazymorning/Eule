package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.text.TextRange
import io.github.hazymorning.malu.data.BlockKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SyntaxTest {
    private fun braceIssues(kind: BlockKind, code: String) =
        Lint.check(kind, code, null).filter { it.issue == Issue.BRACE_UNCLOSED || it.issue == Issue.BRACE_UNEXPECTED }

    private fun quote(code: String, at: Int = 0, script: Boolean = true) = Syntax.quoteAt(code, at, script)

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
        assertEquals(emptyList<Diagnostic>(), braceIssues(BlockKind.SCRIPT, script))
    }

    @Test
    fun aSlashAfterAValueDivides() {
        assertEquals(emptyList<Diagnostic>(), braceIssues(BlockKind.SCRIPT, "const half = (a + b) / 2; const share = done / all; const ratio = list[0] / 3;"))
        assertTrue(braceIssues(BlockKind.SCRIPT, "const broken = (a + b / 2;").any { it.issue == Issue.BRACE_UNCLOSED })
    }

    @Test
    fun aRegularExpressionIsColoredAsOneString() {
        val script = """const quotes = /["']/g;"""
        val regex = script.indexOf('/')
        assertTrue(Highlighter.spans(BlockKind.SCRIPT, script).contains(Span(regex, script.indexOf(';'), Token.STRING)))
    }

    @Test
    fun aStringEndsAtItsOwnQuoteAndKeepsWhatABackslashEscapes() {
        val code = """"say \"hi\"" + 'it\'s'"""
        val first = quote(code)!!
        assertEquals(Quote.Kind.STRING, first.kind)
        assertEquals(code.indexOf(" +"), first.end)
        assertEquals(code.length, quote(code, code.indexOf('\''))!!.end)
    }

    @Test
    fun onlyATemplateRunsOnAcrossALineBreakThatIsNotEscaped() {
        assertEquals("'open".length, quote("'open\nnext'")!!.end)
        assertEquals("`two\nlines`".length, quote("`two\nlines`")!!.end)
        assertEquals("'one\\\nline'".length, quote("'one\\\nline'")!!.end)
    }

    @Test
    fun aTemplateRunsOnPastTheQuotesAndBracesOfItsSubstitutions() {
        val nested = "const row = `<li>${'$'}{items.map((x) => `<b>${'$'}{x}</b>`).join('')}</li>`;\nfunction f() {\n  return (1;"
        assertEquals(nested.indexOf("`;") + 1, quote(nested, nested.indexOf('`'))!!.end)
        assertEquals(listOf("{", "("), braceIssues(BlockKind.SCRIPT, nested).map { it.argument })
        val function = nested.indexOf("function")
        assertTrue(Highlighter.spans(BlockKind.SCRIPT, nested).contains(Span(function, function + "function".length, Token.KEYWORD)))

        val braces = "`${'$'}{ { a: '}' }.a }${'$'}{s.replace(/}/g, '')}` + 1"
        assertEquals(braces.indexOf(" +"), quote(braces)!!.end)
    }

    @Test
    fun aStyleHasNeitherLineCommentsNorTemplatesNorRegularExpressions() {
        assertNull(quote("// note", script = false))
        assertNull(quote("`x`", script = false))
        assertNull(quote("/ 2", script = false))
        assertEquals(Quote.Kind.COMMENT, quote("/* note */ a", script = false)!!.kind)
        assertEquals("/* note */".length, quote("/* note */ a", script = false)!!.end)
    }

    @Test
    fun aCommentWithoutItsEndRunsToTheEndAndIsTheOneProblem() {
        val code = "a { color: red; } b { /* open"
        val start = code.indexOf("/*")
        val quote = quote(code, start, script = false)!!
        assertEquals(Quote.Kind.OPEN_COMMENT, quote.kind)
        assertEquals(code.length, quote.end)
        val found = Lint.check(BlockKind.STYLE, code, null).single()
        assertEquals(Issue.COMMENT_OPEN, found.issue)
        assertEquals(TextRange(start, start + 2), found.range)
    }

    @Test
    fun theColorsAndTheBracketCheckReadAnEscapedQuoteAlike() {
        val code = """a::after { content: "\"}"; } b { color: red; }"""
        val string = Highlighter.spans(BlockKind.STYLE, code).single { it.token == Token.STRING }
        assertEquals(code.indexOf('"'), string.start)
        assertEquals(code.indexOf(';'), string.end)
        assertEquals(emptyList<Diagnostic>(), braceIssues(BlockKind.STYLE, code))
        assertTrue(braceIssues(BlockKind.STYLE, "a { content: \"}\";").any { it.issue == Issue.BRACE_UNCLOSED })
    }
}
