package io.github.hazymorning.balm.content

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.FontFile
import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.data.LegacyData
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

/** A font in a backup: what it is, and its file in Base64. */
@Serializable
data class BackupFont(val family: String, val weight: Int = 400, val italic: Boolean = false, val format: String, val data: String)

/** A whole library in one file, with the fonts its stylesheets may use. */
@Serializable
data class Backup(
    val format: String = Transfer.FORMAT,
    val version: Int = 1,
    val blocks: List<Block>,
    val fonts: List<BackupFont> = emptyList(),
)

/** What an opened file turned out to be. */
sealed interface Imported {
    data class Everything(val blocks: List<Block>, val fonts: List<BackupFont> = emptyList()) : Imported
    data class Single(val block: Block) : Imported
}

/** Files in and out: single stylesheets, modules and scripts, and backups of everything. */
object Transfer {
    const val FORMAT = "balm-backup"
    const val BACKUP_MIME = "application/json"
    // Fonts make a backup large: a few of them, in Base64.
    private const val MAX_SIZE = 64 * 1024 * 1024

    fun backup(library: Library, fonts: List<Pair<FontFile, ByteArray>> = emptyList()): String {
        val packed = fonts.map { (font, bytes) ->
            BackupFont(font.family, font.weight, font.italic, font.format, Base64.getEncoder().encodeToString(bytes))
        }
        return HaJson.encodeToString(Backup.serializer(), Backup(blocks = library.blocks, fonts = packed))
    }

    /** The fonts of a backup, as files again; a broken one is left out. */
    fun unpack(fonts: List<BackupFont>): List<Pair<String, ByteArray>> = fonts.mapNotNull { font ->
        runCatching { "${font.family}.${font.format}" to Base64.getDecoder().decode(font.data) }.getOrNull()
    }

    fun backupName(): String = "balm-backup-${LocalDate.now()}.json"

    fun fileName(block: Block): String {
        val base = block.name.replace(Regex("""[\\/:*?"<>|\s]+"""), "-").trim('-').take(60)
        return "${base.ifEmpty { block.kind.name.lowercase() }}.${block.kind.extension}"
    }

    /** Reads a file the user picked; null when it is neither a backup nor a stylesheet, module or script. */
    suspend fun read(context: Context, uri: Uri): Imported? = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val name = resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) cursor.getString(0) else null
        }
        val bytes = resolver.openInputStream(uri)?.use { stream ->
            val out = ByteArrayOutputStream()
            val buffer = ByteArray(8192)
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                out.write(buffer, 0, count)
                if (out.size() > MAX_SIZE) throw IOException("too large")
            }
            out.toByteArray()
        } ?: throw IOException("unreadable")
        parse(name, resolver.getType(uri), bytes.decodeToString())
    }

    fun parse(name: String?, mime: String?, text: String): Imported? {
        val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val kind = when {
            extension == "css" || mime == "text/css" -> BlockKind.STYLE
            extension in setOf("html", "htm") || mime == "text/html" -> BlockKind.MODULE
            extension in setOf("js", "mjs") || mime == "text/javascript" || mime == "application/javascript" -> BlockKind.SCRIPT
            else -> null
        }
        if (kind != null) {
            val blockName = name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: kind.name.lowercase()
            return Imported.Single(Block(kind = kind, name = blockName, content = text))
        }
        val backup = runCatching { HaJson.decodeFromString(Backup.serializer(), text) }.getOrNull() ?: return null
        if (backup.format != FORMAT) return null
        // An edited backup may name the same ID twice; lists need each one once.
        val seen = HashSet<String>()
        val blocks = backup.blocks.map { if (seen.add(it.id)) it else it.copy(id = UUID.randomUUID().toString()) }
        return Imported.Everything(blocks, backup.fonts)
    }

    /** Blocks to add next to existing ones get new identities, so nothing collides. */
    fun fresh(blocks: List<Block>): List<Block> = blocks.map { it.copy(id = UUID.randomUUID().toString()) }

    suspend fun write(context: Context, uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.encodeToByteArray()) }
            ?: throw IOException("unwritable")
    }

    /** A share sheet for [content] as a file named [fileName]. */
    suspend fun shareIntent(context: Context, fileName: String, mime: String, content: String): Intent =
        withContext(Dispatchers.IO) {
            val folder = File(context.cacheDir, "${LegacyData.OWN}-share").apply { mkdirs() }
            folder.listFiles()?.forEach { it.delete() }
            val file = File(folder, fileName)
            file.writeText(content)
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.files", file)
            val send = Intent(Intent.ACTION_SEND)
                .setType(mime)
                .putExtra(Intent.EXTRA_STREAM, uri)
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            Intent.createChooser(send, fileName)
        }
}
