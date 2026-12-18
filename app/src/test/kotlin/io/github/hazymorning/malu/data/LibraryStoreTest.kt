package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class LibraryStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    @Test
    fun aFileIsWrittenWholeAndReadBack() {
        val file = File(folder.root, "deep/inside/numbers.json")
        val json = JsonFile(file, Int.serializer())
        assertNull(json.read())
        assertFalse(json.exists())
        assertTrue(json.tryWrite(42))
        assertEquals(42, json.read())
        assertEquals(listOf("numbers.json"), file.parentFile?.list()?.toList())
        json.delete()
        assertFalse(file.exists())
    }

    @Test
    fun aFileThatCannotBeReadReadsAsNothing() {
        val file = folder.newFile("numbers.json").apply { writeText("{ not json") }
        val json = JsonFile(file, Int.serializer())
        assertNull(json.read())
        assertTrue(json.exists())
    }

    @Test
    fun theLibraryComesBackAsItWasSaved() = runTest {
        val file = File(folder.root, "library.json")
        val library = LibraryStore(file, this).apply { load() }
        val card = library.add(BlockKind.MODULE, "Lights", "<p></p>")
        library.add(BlockKind.STYLE, "Look", "p { color: red }")
        library.setEnabled(card.id, false)
        library.flush()
        val again = LibraryStore(file, this).apply { load() }
        assertEquals(library.library.value, again.library.value)
        assertFalse(again.loadFailed.value)
        assertFalse(again.library.value[card.id]!!.enabled)
    }

    @Test
    fun whatChangedBeforeTheLibraryWasReadIsKeptOnTopOfIt() = runTest {
        val file = File(folder.root, "library.json")
        val stored = Library(listOf(Block(id = "a", kind = BlockKind.MODULE, name = "Lights", content = "<p></p>")))
        file.writeText(HaJson.encodeToString(Library.serializer(), stored))
        val library = LibraryStore(file, this)
        library.update { it.copy(blocks = it.blocks.map { block -> block.copy(name = block.name.uppercase()) }) }
        library.load()
        assertEquals(listOf("LIGHTS"), library.library.value.blocks.map { it.name })
        library.flush()
        assertEquals(library.library.value, HaJson.decodeFromString(Library.serializer(), file.readText()))
    }

    @Test
    fun anUnreadableLibraryStartsEmptyAndSaysSo() = runTest {
        val file = folder.newFile("library.json").apply { writeText("{ broken") }
        val library = LibraryStore(file, this).apply { load() }
        assertTrue(library.loadFailed.value)
        assertTrue(library.library.value.blocks.isEmpty())
        assertTrue(library.flush())
        assertEquals("the file stays until something new is saved", "{ broken", file.readText())
        library.add(BlockKind.MODULE, "Lights", "<p></p>")
        library.flush()
        assertEquals(listOf("Lights"), HaJson.decodeFromString(Library.serializer(), file.readText()).blocks.map { it.name })
    }
}
