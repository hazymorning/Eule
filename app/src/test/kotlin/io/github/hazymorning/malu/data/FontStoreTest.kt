package io.github.hazymorning.malu.data

import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.builtins.ListSerializer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class FontStoreTest {
    @get:Rule
    val folder = TemporaryFolder()

    private val font = FontFile(id = "a", family = "Cabin", format = "woff2", hash = "h")

    private fun stored(): Pair<File, FontStore> {
        val dir = folder.newFolder("fonts")
        File(dir, "a.woff2").writeBytes(byteArrayOf(1, 2))
        File(dir, "fonts.json").writeText(HaJson.encodeToString(ListSerializer(FontFile.serializer()), listOf(font)))
        return dir to FontStore(dir).apply { load() }
    }

    @Test
    fun aDeletedFontComesBackWithItsFile() {
        val (_, fonts) = stored()
        assertEquals(font, fonts.delete("a"))
        assertTrue(fonts.fonts.value.isEmpty())
        fonts.restore(font)
        assertEquals(listOf(font), fonts.fonts.value)
        assertEquals(listOf<Byte>(1, 2), fonts.file(font).readBytes().toList())
    }

    @Test
    fun aFontBeyondTheLimitIsTooLarge() {
        val (_, fonts) = stored()
        assertEquals(FontAdded.TooLarge, fonts.add(ByteArray(FontStore.MAX_SIZE + 1), "large.ttf"))
        assertEquals(listOf(font), fonts.fonts.value)
    }

    @Test
    fun theNextStartClearsAwayDeletedFontsAndUnfinishedWrites() {
        val (dir, fonts) = stored()
        fonts.delete("a")
        File(dir, "b.woff2.new").writeBytes(byteArrayOf(3))
        FontStore(dir).load()
        assertEquals(listOf("fonts.json"), dir.list()?.toList())
    }
}
