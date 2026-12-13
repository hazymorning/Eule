package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.FontFile
import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.ha.EntitySnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class FontPreloadTest {
    private val style = Block(kind = BlockKind.STYLE, name = "Look", content = "@font-face { src: url(\"/_balm/cabin.woff2\") }")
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
        assertEquals(listOf("/_balm/cabin.woff2"), preloads(listOf(style), PageFonts()))
    }

    @Test
    fun theChosenFontTakesItsPlaceWithItsUprightFaces() {
        assertEquals(
            listOf("/_balm/font/upright.ttf", "/_balm/font/bold.ttf"),
            preloads(listOf(style), PageFonts(listOf(upright, bold, italic, other), "Lora")),
        )
    }

    @Test
    fun nothingIsAskedForThatNoStylesheetUses() {
        assertEquals(emptyList<String>(), preloads(emptyList(), PageFonts(listOf(upright))))
    }
}
