package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.ha.EntitySnapshot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PageFontsTest {
    private val style = Block(kind = BlockKind.STYLE, name = "Look", content = "@font-face { src: url(\"/_malu/cabin.woff2\") }")
    private val upright = FontFile("upright", "Lora", 400, false, "ttf", "a")
    private val bold = FontFile("bold", "Lora", 700, false, "ttf", "b")
    private val italic = FontFile("italic", "Lora", 400, true, "ttf", "c")
    private val other = FontFile("other", "Inter", 400, false, "woff2", "d")

    private fun preloads(styles: List<Block>, fonts: PageFonts): List<String> =
        Regex("<link rel=\"preload\" href=\"([^\"]+)\" as=\"font\" crossorigin>")
            .findAll(PageBuilder.dashboard(Library(styles), EntitySnapshot(), Insets(), "en", fonts).html)
            .map { it.groupValues[1] }.toList()

    @Test
    fun cabinIsAskedForWhereAStylesheetBringsIt() {
        assertEquals(listOf("/_malu/cabin.woff2"), preloads(listOf(style), PageFonts()))
    }

    @Test
    fun theChosenFontTakesItsPlaceWithItsUprightFaces() {
        assertEquals(
            listOf("/_malu/font/upright.ttf", "/_malu/font/bold.ttf"),
            preloads(listOf(style), PageFonts(listOf(upright, bold, italic, other), "Lora")),
        )
    }

    @Test
    fun nothingIsAskedForThatNoStylesheetUses() {
        assertEquals(emptyList<String>(), preloads(emptyList(), PageFonts(listOf(upright))))
    }

    @Test
    fun cabinComesWithTheAppForAnyDashboard() {
        // Chosen without a file of the user's, Cabin comes from the app; a family of the user's by that name takes its place.
        val page = PageBuilder.dashboard(Library(emptyList()), EntitySnapshot(), Insets(), "en", PageFonts(emptyList(), PageBuilder.CABIN)).html
        assertTrue(page.contains("@font-face{font-family:\"Cabin\";src:url(\"/_malu/cabin.woff2\") format(\"woff2\");font-weight:400 700;font-display:block}"))
        assertTrue(page.contains(":root{--malu-font:\"Cabin\";font-family:\"Cabin\",system-ui,sans-serif}"))
        assertEquals(listOf("/_malu/cabin.woff2"), preloads(emptyList(), PageFonts(emptyList(), PageBuilder.CABIN)))
        val mine = FontFile("mine", "Cabin", 400, false, "ttf", "f")
        assertEquals(listOf("/_malu/font/mine.ttf"), preloads(emptyList(), PageFonts(listOf(mine), PageBuilder.CABIN)))
        val own = PageBuilder.dashboard(Library(emptyList()), EntitySnapshot(), Insets(), "en", PageFonts(listOf(mine), PageBuilder.CABIN)).html
        assertFalse(own.contains("/_malu/cabin.woff2"))
    }

    @Test
    fun aFontsNameStaysInItsString() {
        val hostile = FontFile("hostile", "Lora\"}\n*{display:none}</style><script>", 400, false, "ttf", "e")
        val html = PageBuilder.dashboard(Library(emptyList()), EntitySnapshot(), Insets(), "en", PageFonts(listOf(hostile), hostile.family)).html
        assertFalse("</style><script>" in html)
        assertEquals(
            "\"Lora\\22 }\\a *{display:none}\\3c /style>\\3c script>\"",
            Regex("@font-face\\{font-family:(.*?);src:").find(html)?.groupValues?.get(1),
        )
    }
}
