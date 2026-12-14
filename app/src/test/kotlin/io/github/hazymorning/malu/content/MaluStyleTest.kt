package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MaluStyleTest {
    private val texts = Cards.Texts { "name $it" }

    @Test
    fun theCurrentStyleStaysAsItIs() {
        assertNull(MaluStyle.renewal(MaluStyle.STYLESHEET))
        assertNull(MaluStyle.renewal(MaluStyle.SCRIPT))
    }

    @Test
    fun aChangedCopyIsTheUsersOwn() {
        assertNull(MaluStyle.renewal(MaluStyle.SCRIPT + "\n// mine"))
        assertNull(MaluStyle.renewal(MaluStyle.STYLESHEET.replace("#F7F5F1", "#FFFFFF")))
    }

    @Test
    fun theStyleComesAsItsStylesheetScriptAndIcons() {
        val blocks = MaluStyle.blocks(texts)
        assertEquals(listOf(BlockKind.STYLE, BlockKind.SCRIPT, BlockKind.MODULE), blocks.map { it.kind })
        assertEquals(listOf(MaluStyle.STYLESHEET, MaluStyle.SCRIPT, MaluStyle.ICONS), blocks.map { it.content })
        assertTrue(blocks.all(MaluStyle::isMalu))
    }

    @Test
    fun theUsersOwnBlocksAreNotTheStyle() {
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.STYLE, name = "Mine", content = "body { margin: 0 }")))
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.SCRIPT, name = "Mine", content = "console.log(1)")))
        assertFalse(MaluStyle.isMalu(Block(kind = BlockKind.MODULE, name = "Card", content = "<div class=\"card\"></div>")))
    }

    @Test
    fun theStyleComesWholeIntoAnEmptyLibrary() {
        val library = Library().withMaluStyle(MaluStyle.blocks(texts))
        assertEquals(listOf(BlockKind.STYLE, BlockKind.SCRIPT, BlockKind.MODULE), library.blocks.map { it.kind })
        assertTrue(library.blocks.all { it.enabled })
    }

    @Test
    fun aPartThatIsThereIsNeverAddedTwice() {
        val (_, script, icons) = MaluStyle.blocks(texts)
        val library = Library(listOf(script, icons)).withMaluStyle(MaluStyle.blocks(texts))
        assertEquals(1, library.of(BlockKind.SCRIPT).size)
        assertEquals(1, library.of(BlockKind.MODULE).size)
        assertEquals(script.id, library.of(BlockKind.SCRIPT).single().id)
        assertEquals(MaluStyle.STYLESHEET, library.of(BlockKind.STYLE).single().content)
    }

    @Test
    fun aPartThatIsOffGoesOnInsteadOfAgain() {
        val (style, script, icons) = MaluStyle.blocks(texts)
        val off = Library(listOf(style.copy(enabled = false), script.copy(enabled = false), icons))
        val library = off.withMaluStyle(MaluStyle.blocks(texts))
        assertEquals(off.blocks.map { it.id }, library.blocks.map { it.id })
        assertTrue(library.blocks.all { it.enabled })
    }

    @Test
    fun theUsersOwnScriptDoesNotStandInForTheStyles() {
        val mine = Block(kind = BlockKind.SCRIPT, name = "Mine", content = "console.log(1)")
        val library = Library(listOf(mine)).withMaluStyle(MaluStyle.blocks(texts))
        assertEquals(2, library.of(BlockKind.SCRIPT).size)
        assertTrue(library.of(BlockKind.SCRIPT).any(MaluStyle::isMalu))
    }

    @Test
    fun onlyVisibleModulesCountAsCards() {
        val card = Block(kind = BlockKind.MODULE, name = "Card", content = "<div class=\"card\"></div>")
        val hidden = Block(kind = BlockKind.MODULE, name = "Hidden", content = "<p>off</p>", enabled = false)
        val library = Library(MaluStyle.blocks(texts) + hidden)
        assertTrue(MaluStyle.isSprite(MaluStyle.ICONS))
        assertFalse(MaluStyle.isSprite(card.content))
        assertEquals(emptyList<Block>(), library.cards())
        assertEquals(listOf(card), Library(library.blocks + card).cards())
    }
}
