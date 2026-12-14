package io.github.hazymorning.malu

import io.github.hazymorning.malu.content.MaluStyle
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class FormerNameTest {
    private val old = FormerName.NAME
    private val title = old.replaceFirstChar(Char::uppercaseChar)

    @Test
    fun theNamesPagesUseGetTheNewName() {
        val before = """
            :root { color: var(--$old-ink); padding-bottom: var(--$old-inset-bottom) }
            html.$old-editing [data-$old-root] #$old-settings { }
            addEventListener("$old-back", () => {});
            window.${old}Native.postMessage(""); chart.${old}Points = [];
            fetch("/_$old/font/a.woff2"); location.href = "https://$old.localhost/";
            localStorage.getItem("$old.favorites"); const refused = error && error.$old; error.$old.code;
        """.trimIndent()
        val after = """
            :root { color: var(--malu-ink); padding-bottom: var(--malu-inset-bottom) }
            html.malu-editing [data-malu-root] #malu-settings { }
            addEventListener("malu-back", () => {});
            window.maluNative.postMessage(""); chart.maluPoints = [];
            fetch("/_malu/font/a.woff2"); location.href = "https://malu.localhost/";
            localStorage.getItem("malu.favorites"); const refused = error && error.malu; error.malu.code;
        """.trimIndent()
        assertEquals(after, FormerName.rename(before))
    }

    @Test
    fun theAppsNameInWordsGetsTheNewName() {
        assertEquals("/*\n * Malu style: cards */", FormerName.rename("/*\n * $title style: cards */"))
        assertEquals("Malu-Stil, des Malus", FormerName.rename("$title-Stil, des ${title}s"))
    }

    @Test
    fun entitiesAndOtherWordsStayAsTheyAre() {
        val text = "sensor.${old}_room light.${old}oral ${old}y \"${old}\" ${title}oral"
        assertSame(text, FormerName.rename(text))
        assertSame(MaluStyle.STYLESHEET, FormerName.rename(MaluStyle.STYLESHEET))
    }

    @Test
    fun aBlockGetsTheNewNameInItsNameAndText() {
        val block = Block(kind = BlockKind.STYLE, name = "$title style", content = "a { color: var(--$old-ink) }")
        val renamed = FormerName.rename(block)
        assertEquals("Malu style", renamed.name)
        assertEquals("a { color: var(--malu-ink) }", renamed.content)
        assertEquals(block.id, renamed.id)
        assertSame(renamed, FormerName.rename(renamed))
    }
}
