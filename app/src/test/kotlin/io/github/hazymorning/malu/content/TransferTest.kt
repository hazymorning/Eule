package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class TransferTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun module(id: String, content: String = "<p>Hello</p>") = Block(id = id, kind = BlockKind.MODULE, name = "Card", content = content)

    /** The blocks a backup of [blocks] brings back, or null where it is not imported. */
    private fun imported(blocks: List<Block>): List<Block>? =
        (Transfer.parse("backup.json", Transfer.BACKUP_MIME, Transfer.backup(Library(blocks))) as? Imported.Everything)?.blocks

    @Test
    fun anIdWithAQuoteAndMarkupIsReplacedOnImport() {
        val hostile = "x\"><img src=x onerror=alert(1)>"
        val blocks = imported(listOf(module(hostile), module("kept_1-a"), module("kept_1-a"), module("a".repeat(65))))!!
        assertTrue(blocks.all { Regex("[A-Za-z0-9_-]{1,64}").matches(it.id) })
        assertEquals("kept_1-a", blocks[1].id)
        assertEquals(4, blocks.map { it.id }.toSet().size)
    }

    @Test
    fun codeBeyondTheLimitsIsNotImported() {
        val most = "a".repeat(Transfer.MAX_BLOCK_TEXT)
        assertTrue(Transfer.parse("look.css", "text/css", most) is Imported.Single)
        assertEquals(Imported.TooLarge, Transfer.parse("look.css", "text/css", most + "a"))
        assertEquals(Imported.TooLarge, parsed(listOf(module("a", most + "a"))))
        assertEquals(Imported.TooLarge, parsed(List(Transfer.MAX_BLOCKS + 1) { module("m$it") }))
        assertEquals(Imported.TooLarge, parsed(listOf(module("a").copy(name = "n".repeat(Transfer.MAX_NAME + 1)))))
        val full = Transfer.MAX_BACKUP_TEXT / Transfer.MAX_BLOCK_TEXT
        assertEquals(Imported.TooLarge, parsed(List(full) { module("m$it", most) }))
    }

    @Test
    fun codeUpToTheLimitsIsImported() {
        assertEquals(Transfer.MAX_BLOCKS, imported(List(Transfer.MAX_BLOCKS) { module("m$it") })?.size)
        // Names count towards the whole, so the largest backup leaves room for them.
        val full = Transfer.MAX_BACKUP_TEXT / Transfer.MAX_BLOCK_TEXT
        val most = "a".repeat(Transfer.MAX_BLOCK_TEXT - "Card".length)
        assertEquals(full, imported(List(full) { module("m$it", most) })?.size)
        assertNull(Transfer.parse("notes.txt", "text/plain", "Hello"))
    }

    @Test
    fun whatWasSharedIsForgottenAndTheRestOfTheCacheStays() {
        val cache = folder.newFolder("cache")
        // Where the share sheet takes files from, as res/xml/file_paths.xml names it.
        val shared = File(cache, "malu-share").apply { mkdirs() }
        File(shared, "malu-backup.json").writeText(Transfer.backup(Library(listOf(module("a")))))
        val fetched = File(cache, "malu-http").apply { mkdirs() }
        File(fetched, "journal").writeText("libcore.io.DiskLruCache")
        Transfer.forgetShared(cache)
        assertFalse(shared.exists())
        assertTrue(File(fetched, "journal").exists())
        // Nothing shared since: nothing to forget, and no error.
        Transfer.forgetShared(cache)
        assertFalse(shared.exists())
    }

    private fun parsed(blocks: List<Block>) = Transfer.parse("backup.json", Transfer.BACKUP_MIME, Transfer.backup(Library(blocks)))
}
