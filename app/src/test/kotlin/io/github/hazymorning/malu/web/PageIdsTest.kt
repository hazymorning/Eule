package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.ha.EntitySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageIdsTest {
    @Test
    fun anIdStaysInItsAttribute() {
        val hostile = "x\"><script>alert(1)</script>&"
        val library = Library(
            listOf(
                Block(id = hostile, kind = BlockKind.MODULE, name = "Card", content = "<p>Hello</p>"),
                Block(id = hostile, kind = BlockKind.SCRIPT, name = "Clock", content = "tick()"),
            ),
        )
        val page = PageBuilder.dashboard(library, EntitySnapshot(), Insets(), "en")
        assertFalse("<script>alert(1)" in page.html)
        val escaped = "x&quot;>&lt;script>alert(1)&lt;/script>&amp;"
        assertTrue("id=\"module-$escaped\"" in page.html)
        assertTrue("src=\"${PageBuilder.SCRIPT_PATH}$escaped.js?v=" in page.html)
        assertEquals(listOf(hostile), page.modules)
        assertEquals("tick()", page.scripts[hostile])
    }

    @Test
    fun aModulesNameNeverBecomesAPlaceholder() {
        val name = "{{ input_text.door_code }} · Header"
        val library = Library(listOf(Block(id = "a", kind = BlockKind.MODULE, name = name, content = "<p>Hello</p>")))
        val page = PageBuilder.dashboard(library, EntitySnapshot(), Insets(), "en")
        val written = Regex("""data-module="([^"]*)"""").find(page.html)!!.groupValues[1]
        assertFalse(written, "{{" in written)
        assertEquals("the name still reads as it is", name, written.replace("\u200B", ""))
    }
}
