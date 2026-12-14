package io.github.hazymorning.malu.content

import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import java.security.MessageDigest

/** The default dashboard style, shipped as resources and copied into a library as ordinary blocks. */
object MaluStyle {
    val STYLESHEET: String by lazy { read("style.css") }
    val SCRIPT: String by lazy { read("script.js") }

    /** SVG symbols that cards draw with `<use href="#name"/>`. */
    val ICONS: String by lazy { read("icons.html") }

    /** Tells the Malu stylesheet apart from the user's own. */
    const val MARK = "Malu style:"

    /** Tells the Malu script apart from the user's own. */
    const val SCRIPT_MARK = "Malu script:"

    /** The Malu style as blocks of a library: the stylesheet, the script and the icons. */
    fun blocks(texts: Cards.Texts): List<Block> = listOf(
        Block(kind = BlockKind.STYLE, name = texts.string(R.string.example_style), content = STYLESHEET),
        Block(kind = BlockKind.SCRIPT, name = texts.string(R.string.example_script), content = SCRIPT),
        Block(kind = BlockKind.MODULE, name = texts.string(R.string.example_icons), content = ICONS),
    )

    /** Whether [block] is a part of the Malu style, as [blocks] makes them. */
    fun isMalu(block: Block): Boolean = when (block.kind) {
        BlockKind.STYLE -> MARK in block.content
        BlockKind.SCRIPT -> SCRIPT_MARK in block.content
        BlockKind.MODULE -> isSprite(block.content)
    }

    /** Whether a module holds only the icons, which the page draws nowhere of their own. */
    fun isSprite(content: String): Boolean = content.trimStart().startsWith("<svg class=\"sprite\"")

    /**
     * SHA-256 hashes of the stylesheets and scripts that earlier releases wrote into libraries. When a file changes,
     * the hash of the version it replaces joins these, so that unchanged copies get the update.
     */
    private val EARLIER_STYLESHEETS = setOf(
        "59c3b3ca3e75be9196782cfa377c35cf0df7651b760c3ccd285eadeef8a62e64", // 0.1.0
        "c39d51805892385c832bbdbfc4b20b9f14fa73a13a8c1f1808659ca62692c7d7", // 0.1.1 test builds
        "ea2041ba7e603f57eafcfce0690664efacef2245512af9c1d014390b2f004e82",
    )
    private val EARLIER_SCRIPTS = setOf(
        "047971bf002271eca2e65058331eed277d4eee637c404b17092e1db2c8eb960a", // 0.1.0
        "c29c48922ec861bb8809d63ef5a255dd67afb896900c4b32abd8feb4c0e94c1c", // 0.1.1 test builds
        "fefe019b7cbd09d74756b7a351f32d2484318a15325cc691edb7e5599a52b796",
        "bcb394badea644b4f238b607038c0ea7ef568601eade190785c18e4710347f67",
        "777c5871980b3078253a151a0338a2023a6f6f966c9a3f931b5d5bc1c105f884",
        "561d7f48d51f60d228a6adaaf06a86cc420457c6a9ddd029f8cc4cff65d0b7cb",
        "e61996066c5231aa73c5e3ce8c6588ba90cc799eb2a897636fbd746105260c0a",
        "e1cf339b4ca2ba9484d3ff08c6fc173aa3834cd353031bca0962e6a603c1e6e9",
        "17a7b02da8d7168b26621dc0145be33fdd105bfd11f553dfb334368a196ad36d",
        "56ff160e8a48ec60a8abaf7bde09e7eb25ec4f9c8b28f78151d95b3a1696330e",
        "bc50ef5a2af6937cc2b7fcff12d817bdb772c544eb07f358a0f6c9743074bb4c",
        "7aca83ce4520686fe8b19ea85fcf6a8ee9f76505d512869e2e1fd8cd37cd68af",
        "08d68063fd0e88f71479c4c1e6aaa1de128d4f553b62bf88fdfc6453d4c1c48f",
    )

    /** The current text for [content] when it is an earlier release of the stylesheet or the script, unchanged. */
    fun renewal(content: String): String? {
        // Earlier releases began their files with the app's former name, so the hash alone decides.
        val hash = MessageDigest.getInstance("SHA-256").digest(content.toByteArray()).toHexString()
        return when (hash) {
            in EARLIER_STYLESHEETS -> STYLESHEET
            in EARLIER_SCRIPTS -> SCRIPT
            else -> null
        }?.takeIf { it != content }
    }

    private fun read(name: String): String {
        val stream = checkNotNull(MaluStyle::class.java.classLoader?.getResourceAsStream("malu/$name")) { "malu/$name is missing" }
        return stream.use { it.readBytes().decodeToString() }
    }
}

/** The modules that show on the dashboard. */
fun Library.cards(): List<Block> = enabled(BlockKind.MODULE).filterNot { MaluStyle.isSprite(it.content) }

/**
 * This library with the whole Malu style on: a part that is there but switched off goes on, a missing part comes from
 * [parts], and a part that is on stays as it is, so that the script never runs twice.
 */
fun Library.withMaluStyle(parts: List<Block>): Library {
    var blocks = blocks
    for (part in parts) {
        val present = blocks.filter { it.kind == part.kind && MaluStyle.isMalu(it) }
        blocks = when {
            present.any { it.enabled } -> blocks
            present.isNotEmpty() -> blocks.map { if (it.id == present.first().id) it.copy(enabled = true) else it }
            else -> blocks + part
        }
    }
    return copy(blocks = blocks)
}
