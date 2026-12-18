package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.text.TextRange
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Catalog
import io.github.hazymorning.malu.data.CatalogAction
import io.github.hazymorning.malu.ha.EntityState
import org.junit.Assert.assertEquals
import org.junit.Test

class LintTest {
    private val catalog = Catalog(entities = listOf(EntityState("light.desk", "on")), actions = listOf(CatalogAction("light.toggle")))

    private fun check(module: String) = Lint.check(BlockKind.MODULE, module, catalog)

    @Test
    fun markupInACommentIsNotChecked() {
        val module = """
            <!-- <button data-action="light.toggle_old" data-entity="light.gone">{{ light.gone }}</button> -->
            <p>{{ light.desk }}</p>
        """.trimIndent()
        assertEquals(emptyList<Diagnostic>(), check(module))
    }

    @Test
    fun anUnclosedCommentTakesTheRestAndIsTheOneProblem() {
        val module = "<p>{{ light.desk }}</p>\n<!-- <button data-action=\"light.gone\">{{ light.gone }}</button>"
        val start = module.indexOf("<!--")
        assertEquals(listOf(Diagnostic(Severity.ERROR, Issue.COMMENT_OPEN, range = TextRange(start, start + 4))), check(module))
    }

    @Test
    fun theTextOfAStyleOrScriptIsNoMarkup() {
        val module = "<style>p::after { content: \"<b>\"; }</style>\n<script>const open = \"<!--\";</script>\n<p data-entity=\"light.gone\"></p>"
        val at = module.indexOf("light.gone")
        assertEquals(listOf(Diagnostic(Severity.ERROR, Issue.UNKNOWN_ENTITY, "light.gone", TextRange(at, at + "light.gone".length))), check(module))
    }
}
