package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.data.FontStore
import java.nio.ByteBuffer
import java.util.zip.DataFormatException
import java.util.zip.Inflater

/**
 * Reads a font's family, weight and slant from its name and OS/2 tables. WOFF2 tables are Brotli-compressed, so a
 * WOFF2 face is the [known] one, such as from a backup, or else read from its file name.
 */
object FontInfo {
    class Face(val family: String, val weight: Int, val italic: Boolean, val format: String)

    fun read(bytes: ByteArray, fileName: String?, known: Face? = null): Face? = try {
        when (int(bytes, 0)) {
            TRUETYPE, TRUE -> sfnt(bytes, "ttf")
            OPENTYPE -> sfnt(bytes, "otf")
            WOFF -> woff(bytes)
            WOFF2 -> known?.let { woff2(it) } ?: fromName(fileName)
            else -> null
        }
    } catch (e: RuntimeException) {
        // Offsets and lengths come from the file: a broken or hostile one may point anywhere.
        null
    } catch (e: DataFormatException) {
        null
    }

    private fun sfnt(bytes: ByteArray, format: String): Face? {
        val count = short(bytes, 4)
        val tables = (0 until count).associate { index ->
            val record = 12 + index * 16
            String(bytes, record, 4, Charsets.ISO_8859_1) to (int(bytes, record + 8) to int(bytes, record + 12))
        }
        val name = tables["name"]?.let { (offset, length) -> bytes.copyOfRange(offset, offset + length) } ?: return null
        val os2 = tables["OS/2"]?.let { (offset, length) -> bytes.copyOfRange(offset, offset + length) }
        return face(name, os2, format)
    }

    // WOFF holds the same tables, each zlib-compressed unless that would not make it smaller.
    private fun woff(bytes: ByteArray): Face? {
        val count = short(bytes, 12)
        val tables = (0 until count).associate { index ->
            val record = 44 + index * 20
            val tag = String(bytes, record, 4, Charsets.ISO_8859_1)
            val offset = int(bytes, record + 4)
            val packed = int(bytes, record + 8)
            val length = int(bytes, record + 12)
            tag to {
                when {
                    packed < 0 || length !in 0..FontStore.MAX_SIZE -> null
                    packed >= length -> bytes.copyOfRange(offset, offset + length)
                    else -> {
                        val inflater = Inflater()
                        try {
                            inflater.setInput(bytes, offset, packed)
                            ByteArray(length).also { inflater.inflate(it) }
                        } finally {
                            inflater.end()
                        }
                    }
                }
            }
        }
        val name = tables["name"]?.invoke() ?: return null
        return face(name, tables["OS/2"]?.invoke(), "woff")
    }

    /**
     * A family name fit to show and to name in a stylesheet: line breaks and other control characters, which a file or
     * a backup may hold, become spaces, invisible ones such as a change of writing direction go, and the name is no
     * longer than [MAX_FAMILY].
     */
    fun family(name: String): String? = name.replace(INVISIBLE, "").replace(CONTROLS, " ").replace(SPACES, " ").trim()
        .take(MAX_FAMILY).trim().takeIf { it.isNotEmpty() }

    private fun face(name: ByteArray, os2: ByteArray?, format: String): Face? {
        val family = listOfNotNull(nameOf(name, TYPOGRAPHIC_FAMILY), nameOf(name, FAMILY)).firstNotNullOfOrNull(::family)
            ?: return null
        val weight = os2?.takeIf { it.size >= 6 }?.let { short(it, 4) }?.takeIf { it in 1..1000 } ?: 400
        val selection = os2?.takeIf { it.size >= 64 }?.let { short(it, 62) } ?: 0
        val italic = selection and ITALIC != 0 || selection and OBLIQUE != 0
        return Face(family, weight, italic, format)
    }

    // Prefers Windows English, then any Unicode record, then Macintosh.
    private fun nameOf(table: ByteArray, id: Int): String? {
        val count = short(table, 2)
        val strings = short(table, 4)
        val found = (0 until count).map { index ->
            val record = 6 + index * 12
            NameRecord(short(table, record), short(table, record + 4), short(table, record + 6), short(table, record + 8),
                short(table, record + 10))
        }.filter { it.name == id }
        val best = found.minByOrNull { record ->
            when {
                record.platform == WINDOWS && record.language == ENGLISH -> 0
                record.platform == WINDOWS || record.platform == UNICODE -> 1
                else -> 2
            }
        } ?: return null
        val start = strings + best.offset
        val text = if (best.platform == WINDOWS || best.platform == UNICODE) {
            String(table, start, best.length, Charsets.UTF_16BE)
        } else {
            String(table, start, best.length, Charsets.ISO_8859_1)
        }
        return text.takeIf { it.isNotBlank() }
    }

    private fun woff2(known: Face): Face? {
        val family = family(known.family) ?: return null
        return Face(family, known.weight.takeIf { it in 1..1000 } ?: 400, known.italic, "woff2")
    }

    // "Inter-SemiBoldItalic.woff2" is Inter 600 italic, "fraunces-latin-600-normal.woff2" is Fraunces 600.
    private fun fromName(fileName: String?): Face? {
        val base = fileName?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: return null
        val parts = base.split('-', '_').filter { it.isNotEmpty() }
        val style = parts.drop(1).joinToString("").lowercase()
        val weight = parts.drop(1).firstNotNullOfOrNull { part -> part.toIntOrNull()?.takeIf { it in 100..900 && it % 100 == 0 } }
            ?: WEIGHTS.entries.firstOrNull { (word, _) -> style.contains(word) }?.value
            ?: 400
        val family = family(parts.first().replace(Regex("(?<=[a-z])(?=[A-Z])"), " ").replaceFirstChar { it.uppercaseChar() })
            ?: return null
        return Face(family, weight, style.contains("italic") || style.contains("oblique"), "woff2")
    }

    private class NameRecord(val platform: Int, val language: Int, val name: Int, val length: Int, val offset: Int)

    private fun int(bytes: ByteArray, at: Int): Int = ByteBuffer.wrap(bytes, at, 4).int

    private fun short(bytes: ByteArray, at: Int): Int = ByteBuffer.wrap(bytes, at, 2).short.toInt() and 0xffff

    private const val TRUETYPE = 0x00010000
    private const val TRUE = 0x74727565
    private const val OPENTYPE = 0x4f54544f
    private const val WOFF = 0x774f4646
    private const val WOFF2 = 0x774f4632
    private const val FAMILY = 1
    private const val TYPOGRAPHIC_FAMILY = 16
    private const val UNICODE = 0
    private const val WINDOWS = 3
    private const val ENGLISH = 0x409
    private const val ITALIC = 1
    private const val OBLIQUE = 1 shl 9
    private const val MAX_FAMILY = 100
    private val INVISIBLE = Regex("\\p{Cf}")
    private val CONTROLS = Regex("[\\p{Cc}\\p{Zl}\\p{Zp}]")
    private val SPACES = Regex("\\s+")

    // Longer words first, so that "semibold" is not read as "bold".
    private val WEIGHTS = linkedMapOf(
        "extralight" to 200, "ultralight" to 200, "semibold" to 600, "demibold" to 600, "extrabold" to 800,
        "ultrabold" to 800, "thin" to 100, "light" to 300, "medium" to 500, "bold" to 700, "black" to 900, "heavy" to 900,
    )
}
