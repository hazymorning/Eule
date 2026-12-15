package io.github.hazymorning.malu.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class BlockKind(val extension: String, val mimeType: String) {
    @SerialName("style")
    STYLE("css", "text/css"),

    @SerialName("module")
    MODULE("html", "text/html"),

    @SerialName("script")
    SCRIPT("js", "text/javascript"),
}

@Serializable
data class Block(
    val id: String = UUID.randomUUID().toString(),
    val kind: BlockKind,
    val name: String,
    val content: String,
    val enabled: Boolean = true,
    /** The part of the Malu style the app made this block as, such as "style-parts"; null for one of the user's own. */
    val part: String? = null,
    /** The SHA-256 of the text the app last gave the part: while the block still holds that text, the user left it as it is. */
    val base: String? = null,
)

/** Everything the user built; the order within each kind is the order on the dashboard. */
@Serializable
data class Library(val blocks: List<Block> = emptyList()) {
    fun of(kind: BlockKind): List<Block> = blocks.filter { it.kind == kind }
    fun enabled(kind: BlockKind): List<Block> = blocks.filter { it.kind == kind && it.enabled }
    operator fun get(id: String): Block? = blocks.firstOrNull { it.id == id }
}

// IDs go into the dashboard's markup and into the paths its scripts load from.
private val SAFE_ID = Regex("[A-Za-z0-9_-]{1,64}")

/**
 * The blocks with a new ID wherever theirs is not a short run of letters, digits, dashes and underscores, or an earlier
 * block holds it already. Backups and a library that Android restored were written outside the app.
 */
fun List<Block>.withSafeIds(): List<Block> {
    val seen = HashSet<String>()
    return map { block ->
        val kept = SAFE_ID.matches(block.id) && seen.add(block.id)
        if (kept) block else block.copy(id = UUID.randomUUID().toString()).also { seen += it.id }
    }
}
