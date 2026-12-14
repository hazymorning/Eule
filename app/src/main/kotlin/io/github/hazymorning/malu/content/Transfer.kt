package io.github.hazymorning.malu.content

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import io.github.hazymorning.malu.FormerName
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.data.LegacyData
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.data.withSafeIds
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.time.LocalDate
import java.util.Base64
import java.util.UUID

/** A font file in a backup, its bytes in Base64. */
@Serializable
data class BackupFont(val family: String, val weight: Int = 400, val italic: Boolean = false, val format: String, val data: String)

@Serializable
data class Backup(
    val format: String = Transfer.FORMAT,
    val version: Int = 1,
    val blocks: List<Block>,
    val fonts: List<BackupFont> = emptyList(),
)

sealed interface Imported {
    data class Everything(val blocks: List<Block>, val fonts: List<BackupFont>) : Imported
    data class Single(val block: Block) : Imported

    /** More than Malu takes in at once. */
    data object TooLarge : Imported
}

/** Import and export of single stylesheets, modules and scripts, and of whole-library backups. */
object Transfer {
    const val FORMAT = "malu-backup"
    const val BACKUP_MIME = "application/json"
    // Backups carry their fonts in Base64, so they can be large.
    private const val MAX_SIZE = 64 * 1024 * 1024

    // No dashboard's code comes near these; beyond them a file would only weigh on the app's memory and the page.
    internal const val MAX_BLOCK_TEXT = 2 * 1024 * 1024
    internal const val MAX_BLOCKS = 2_000
    internal const val MAX_BACKUP_TEXT = 16 * 1024 * 1024
    internal const val MAX_NAME = 200

    fun backup(library: Library, fonts: List<Pair<FontFile, ByteArray>> = emptyList()): String {
        val packed = fonts.map { (font, bytes) ->
            BackupFont(font.family, font.weight, font.italic, font.format, Base64.getEncoder().encodeToString(bytes))
        }
        return HaJson.encodeToString(Backup.serializer(), Backup(blocks = library.blocks, fonts = packed))
    }

    fun unpack(fonts: List<BackupFont>): List<Pair<BackupFont, ByteArray>> = fonts.mapNotNull { font ->
        runCatching { font to Base64.getDecoder().decode(font.data) }.getOrNull()
    }

    fun backupName(): String = "malu-backup-${LocalDate.now()}.json"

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
                if (out.size() > MAX_SIZE) return@withContext Imported.TooLarge
            }
            out.toByteArray()
        } ?: throw IOException("unreadable")
        parse(name, resolver.getType(uri), bytes.decodeToString())
    }

    /** What [read] makes of a file's text. */
    internal fun parse(name: String?, mime: String?, text: String): Imported? {
        val extension = name?.substringAfterLast('.', "")?.lowercase().orEmpty()
        val kind = when {
            extension == "css" || mime == "text/css" -> BlockKind.STYLE
            extension in setOf("html", "htm") || mime == "text/html" -> BlockKind.MODULE
            extension in setOf("js", "mjs") || mime == "text/javascript" || mime == "application/javascript" -> BlockKind.SCRIPT
            else -> null
        }
        // Files from before the rename use the app's former names for its styles, events and paths.
        if (kind != null) {
            if (text.length > MAX_BLOCK_TEXT) return Imported.TooLarge
            val blockName = name?.substringBeforeLast('.')?.takeIf { it.isNotBlank() } ?: kind.name.lowercase()
            return Imported.Single(FormerName.rename(Block(kind = kind, name = blockName, content = text)))
        }
        val backup = runCatching { HaJson.decodeFromString(Backup.serializer(), text) }.getOrNull() ?: return null
        if (backup.format != FORMAT && backup.format != FormerName.BACKUP_FORMAT) return null
        val blocks = backup.blocks
        if (blocks.size > MAX_BLOCKS || blocks.any { it.content.length > MAX_BLOCK_TEXT || it.name.length > MAX_NAME }) {
            return Imported.TooLarge
        }
        if (blocks.sumOf { it.content.length.toLong() + it.name.length } > MAX_BACKUP_TEXT) return Imported.TooLarge
        // A hand-edited backup may repeat an ID or hold one that is no ID at all; lists and the page need proper ones.
        return Imported.Everything(blocks.withSafeIds().map(FormerName::rename), backup.fonts)
    }

    /** New IDs for blocks added next to existing ones, so that nothing collides. */
    fun fresh(blocks: List<Block>): List<Block> = blocks.map { it.copy(id = UUID.randomUUID().toString()) }

    suspend fun write(context: Context, uri: Uri, content: String) = withContext(Dispatchers.IO) {
        context.contentResolver.openOutputStream(uri, "wt")?.use { it.write(content.encodeToByteArray()) }
            ?: throw IOException("unwritable")
    }

    /**
     * Removes what was shared, such as the last backup. Not when the share sheet closes: the app it went to may read it
     * later, and that reading may even be what starts this app's process.
     */
    fun forgetShared(cacheDir: File) {
        shareFolder(cacheDir).deleteRecursively()
    }

    private fun shareFolder(cacheDir: File) = File(cacheDir, "${LegacyData.OWN}-share")

    suspend fun shareIntent(context: Context, fileName: String, mime: String, content: String): Intent =
        withContext(Dispatchers.IO) {
            val folder = shareFolder(context.cacheDir).apply { mkdirs() }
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
