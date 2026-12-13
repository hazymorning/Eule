package io.github.hazymorning.balm.data

import io.github.hazymorning.balm.content.FontInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.ListSerializer
import java.io.File
import java.security.MessageDigest
import java.util.UUID

/** A font the user added: one file, one family at one weight and slant. */
@Serializable
data class FontFile(
    val id: String,
    val family: String,
    val weight: Int = 400,
    val italic: Boolean = false,
    /** ttf, otf, woff or woff2: the file's ending, and what the page is told it is. */
    val format: String,
    /** The file's SHA-256, so that the same font is not added twice. */
    val hash: String,
)

sealed interface FontAdded {
    data class New(val font: FontFile) : FontAdded
    data class Known(val font: FontFile) : FontAdded
    data object Unreadable : FontAdded
}

/** Fonts on the phone only: the dashboard's pages load them from here, never from the internet. */
class FontStore(private val dir: File) {
    private val index = JsonFile(File(dir, "fonts.json"), ListSerializer(FontFile.serializer()))
    private val state = MutableStateFlow<List<FontFile>>(emptyList())

    val fonts: StateFlow<List<FontFile>> = state.asStateFlow()

    fun load() {
        state.value = index.read().orEmpty().filter { file(it).exists() }
    }

    fun file(font: FontFile): File = File(dir, "${font.id}.${font.format}")

    fun bytes(font: FontFile): ByteArray = file(font).readBytes()

    @Synchronized
    fun add(bytes: ByteArray, fileName: String?, known: FontInfo.Face? = null): FontAdded {
        if (bytes.size > MAX_SIZE) return FontAdded.Unreadable
        val face = FontInfo.read(bytes, fileName, known) ?: return FontAdded.Unreadable
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        state.value.firstOrNull { it.hash == hash }?.let { return FontAdded.Known(it) }
        val font = FontFile(UUID.randomUUID().toString(), face.family, face.weight, face.italic, face.format, hash)
        dir.mkdirs()
        file(font).writeBytes(bytes)
        save(state.value + font)
        return FontAdded.New(font)
    }

    /** Removes a font and returns what [restore] needs to put it back. */
    @Synchronized
    fun delete(id: String): Pair<FontFile, ByteArray>? {
        val font = state.value.firstOrNull { it.id == id } ?: return null
        val bytes = runCatching { bytes(font) }.getOrNull() ?: return null
        file(font).delete()
        save(state.value - font)
        return font to bytes
    }

    @Synchronized
    fun restore(removed: Pair<FontFile, ByteArray>) {
        val (font, bytes) = removed
        if (state.value.any { it.hash == font.hash }) return
        dir.mkdirs()
        file(font).writeBytes(bytes)
        save(state.value + font)
    }

    private fun save(fonts: List<FontFile>) {
        state.value = fonts.sortedWith(compareBy({ it.family.lowercase() }, { it.weight }, { it.italic }))
        index.tryWrite(state.value)
    }

    companion object {
        /** Large enough for the fonts of whole scripts, such as Chinese. */
        const val MAX_SIZE = 32 * 1024 * 1024
    }
}
