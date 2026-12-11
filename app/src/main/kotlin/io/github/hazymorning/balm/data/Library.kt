package io.github.hazymorning.balm.data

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

/** A stylesheet, module or script. */
@Serializable
data class Block(
    val id: String = UUID.randomUUID().toString(),
    val kind: BlockKind,
    val name: String,
    val content: String,
    val enabled: Boolean = true,
)

/** Everything the user built; the order within each kind is the order on the dashboard. */
@Serializable
data class Library(val blocks: List<Block> = emptyList()) {
    fun of(kind: BlockKind): List<Block> = blocks.filter { it.kind == kind }
    fun enabled(kind: BlockKind): List<Block> = blocks.filter { it.kind == kind && it.enabled }
    operator fun get(id: String): Block? = blocks.firstOrNull { it.id == id }
}
