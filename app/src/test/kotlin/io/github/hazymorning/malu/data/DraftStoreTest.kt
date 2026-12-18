package io.github.hazymorning.malu.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

@OptIn(ExperimentalCoroutinesApi::class)
class DraftStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val file by lazy { File(folder.root, "drafts.json") }

    private fun onDisk() = JsonFile(file, MapSerializer(String.serializer(), String.serializer())).read()

    @Test
    fun aDraftReachesTheNextReaderAtOnceAndTheDiskAMomentLater() = runTest {
        val drafts = DraftStore(file, this)
        drafts.put("a", "typed")
        drafts.put("b", "more")
        assertEquals("typed", drafts.get("a"))
        assertFalse(file.exists())
        advanceUntilIdle()
        assertEquals(mapOf("a" to "typed", "b" to "more"), onDisk())
        drafts.remove("a")
        assertNull(drafts.get("a"))
        advanceUntilIdle()
        assertEquals(mapOf("b" to "more"), onDisk())
    }

    @Test
    fun aDraftIsThereBeforeTheStoreWasLoaded() = runTest {
        DraftStore(file, this).apply { put("a", "kept") }.flush()
        assertEquals("kept", DraftStore(file, this).get("a"))
    }

    @Test
    fun aDraftKeptBeforeTheLoadLeavesTheOthersOnTheDisk() = runTest {
        DraftStore(file, this).apply { put("a", "earlier") }.flush()
        val drafts = DraftStore(file, this)
        drafts.put("b", "now")
        drafts.load()
        drafts.flush()
        assertEquals("earlier", drafts.get("a"))
        assertEquals(mapOf("a" to "earlier", "b" to "now"), onDisk())
    }
}
