package io.github.hazymorning.malu.content

import androidx.annotation.StringRes
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.Library
import java.security.MessageDigest

/**
 * The default dashboard style, shipped as resources and copied into a library as ordinary blocks, one for each of its
 * parts. A part's block remembers which part it is and the text the app gave it ([Block.part], [Block.base]): while it
 * still holds that text, a newer release of the app puts its own in place; once the user changed it, it is theirs, and
 * the app only says that a newer one is there.
 */
object MaluStyle {
    /**
     * The parts, in the order the library holds them within their kind. The music parts come only with a dashboard that
     * has players ([music]).
     */
    enum class Part(val key: String, val kind: BlockKind, private val file: String, @StringRes val title: Int, val music: Boolean = false) {
        BASICS("style-basics", BlockKind.STYLE, "style-basics.css", R.string.style_part_basics),
        PARTS("style-parts", BlockKind.STYLE, "style-parts.css", R.string.style_part_parts),
        VIEWS("style-views", BlockKind.STYLE, "style-views.css", R.string.style_part_views),
        MUSIC("style-music", BlockKind.STYLE, "style-music.css", R.string.style_part_music, music = true),
        CORE("script-core", BlockKind.SCRIPT, "script-core.js", R.string.script_part_core),
        SCRIPT_VIEWS("script-views", BlockKind.SCRIPT, "script-views.js", R.string.script_part_views),
        SCRIPT_MUSIC("script-music", BlockKind.SCRIPT, "script-music.js", R.string.script_part_music, music = true),
        ICONS("icons", BlockKind.MODULE, "icons.html", R.string.example_icons),
        ;

        val content: String by lazy { read(file) }
        val hash: String by lazy { sha256(content) }

        fun block(texts: Cards.Texts, enabled: Boolean = true) =
            Block(kind = kind, name = texts.string(title), content = content, enabled = enabled, part = key, base = hash)
    }

    /** The user's own stylesheet: made empty with the style, after its parts so that its rules win, and never updated. */
    const val OWN = "style-own"

    fun own(texts: Cards.Texts, enabled: Boolean = true) = Block(
        kind = BlockKind.STYLE,
        name = texts.string(R.string.style_own),
        content = "/*\n * ${texts.string(R.string.style_own_hint)}\n * :root { --page: #FFFFFF; }\n */\n",
        enabled = enabled,
        part = OWN,
    )

    /** Tells the Malu stylesheet apart from the user's own. */
    const val MARK = "Malu style:"

    /** Tells the Malu script apart from the user's own. */
    const val SCRIPT_MARK = "Malu script:"

    /** What a module that shows the player holds: the speakers it shows. */
    private const val PLAYER = "data-speakers="

    /**
     * The Malu style as blocks of a library: its stylesheets and the user's own after them, its scripts and its icons; with
     * [music] also the parts for the music view.
     */
    fun blocks(texts: Cards.Texts, music: Boolean = false): List<Block> = parts(BlockKind.STYLE, texts, music = music) + own(texts) +
        parts(BlockKind.SCRIPT, texts, music = music) + Part.ICONS.block(texts)

    private fun parts(kind: BlockKind, texts: Cards.Texts, enabled: Boolean = true, music: Boolean = false) =
        Part.entries.filter { it.kind == kind && (music || !it.music) }.map { it.block(texts, enabled) }

    /** Whether [block] is a part of the Malu style, as [blocks] makes them, or the style from before it came in parts. */
    fun isMalu(block: Block): Boolean = when (block.kind) {
        BlockKind.STYLE -> MARK in block.content
        BlockKind.SCRIPT -> SCRIPT_MARK in block.content
        BlockKind.MODULE -> isSprite(block.content)
    }

    /** Whether a module holds only the icons, which the page draws nowhere of their own. */
    fun isSprite(content: String): Boolean = content.trimStart().startsWith("<svg class=\"sprite\"")

    /** Whether [library] has a module that shows the player, which needs the music parts. */
    fun needsMusic(library: Library): Boolean = library.blocks.any { it.kind == BlockKind.MODULE && it.enabled && PLAYER in it.content }

    /**
     * The parts [library] lacks although its modules need them, such as the music parts for a player that a module
     * brings: the app offers them and adds them only when asked, with [added].
     */
    fun missing(library: Library): List<Part> =
        if (!needsMusic(library) || library.blocks.none { partOf(it) != null }) emptyList() else Part.entries.filter { part -> part.music && library.blocks.none { it.part == part.key } }

    /** [library] with [parts] added, each right after the part before it, so that the user's own stylesheet stays last. */
    fun added(library: Library, parts: List<Part>, texts: Cards.Texts): Library {
        var blocks = library.blocks
        for (part in parts) {
            if (blocks.any { it.part == part.key }) continue
            val earlier = Part.entries.takeWhile { it != part }.filter { it.kind == part.kind }.map { it.key }
            val at = blocks.indexOfLast { it.part in earlier }
            blocks = if (at < 0) blocks + part.block(texts) else blocks.take(at + 1) + part.block(texts) + blocks.drop(at + 1)
        }
        return if (blocks == library.blocks) library else library.copy(blocks = blocks)
    }

    /** The part [block] is, when the app made it as one this release still has. */
    fun partOf(block: Block): Part? = Part.entries.firstOrNull { it.key == block.part && it.kind == block.kind }

    /** Whether the user changed [block], a part of the style, since the app last gave it its text. */
    fun changed(block: Block): Boolean = partOf(block) != null && block.base != sha256(block.content)

    /** The current release of [block]'s part, when the user changed the block and the app has a newer one; else null. */
    fun update(block: Block): String? {
        val part = partOf(block) ?: return null
        return part.content.takeIf { changed(block) && block.base != part.hash && it != block.content }
    }

    /** [block] with its part's current release in place of the user's changes, and updated again from now on. */
    fun taken(block: Block): Block = partOf(block)?.let { block.copy(content = it.content, base = it.hash) } ?: block

    /** [block] as the user changed it; the notice of the current release goes until the next one. */
    fun kept(block: Block): Block = partOf(block)?.let { block.copy(base = it.hash) } ?: block

    /**
     * SHA-256 hashes of the single stylesheet and script, and of the icons, that releases before the style came in
     * parts wrote into libraries. Copies that are still unchanged become the parts.
     */
    private val EARLIER_STYLESHEETS = setOf(
        "59c3b3ca3e75be9196782cfa377c35cf0df7651b760c3ccd285eadeef8a62e64", // 0.1.0
        "c39d51805892385c832bbdbfc4b20b9f14fa73a13a8c1f1808659ca62692c7d7", // 0.1.1 test builds
        "ea2041ba7e603f57eafcfce0690664efacef2245512af9c1d014390b2f004e82",
        "4812b24a7feca8874be92796fdd4eb9118e634703ceac4127fec73f9cbcb3ad2", // the last single stylesheet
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
        "09b8d829fe36da0dcfab274a716109d4298a9899e1f1b0befb7c40f8717167e6", // the last single script
    )
    private val EARLIER_ICONS = setOf(
        "9429957bc0bb7407c5bfe1e1c610ddbfa7c25f361a31794e437920c0d0f03d9c", // the icons before they were a part, without those of the music
    )

    /**
     * [library] with the Malu style kept current. A part the user left as it was gets the current release. A stylesheet
     * or script from before the style came in parts, still unchanged, becomes the parts in its place, the stylesheet with
     * the user's own empty one after them; the icons become their part. Whatever the user changed stays as it is.
     */
    fun renewed(library: Library, texts: Cards.Texts): Library {
        val blocks = library.blocks.flatMap { block ->
            val part = partOf(block)
            // Earlier releases began their files with the app's former name, so the hash alone decides.
            val hash = sha256(block.content)
            when {
                part != null -> listOf(if (block.base == hash && hash != part.hash) block.copy(content = part.content, base = part.hash) else block)
                block.part != null -> listOf(block)
                block.kind == BlockKind.STYLE && hash in EARLIER_STYLESHEETS -> parts(BlockKind.STYLE, texts, block.enabled) + own(texts, block.enabled)
                block.kind == BlockKind.SCRIPT && hash in EARLIER_SCRIPTS -> parts(BlockKind.SCRIPT, texts, block.enabled)
                block.kind == BlockKind.MODULE && hash in EARLIER_ICONS ->
                    listOf(block.copy(content = Part.ICONS.content, part = Part.ICONS.key, base = Part.ICONS.hash))
                else -> listOf(block)
            }
        }
        return if (blocks == library.blocks) library else library.copy(blocks = blocks)
    }

    private fun read(name: String): String {
        val stream = checkNotNull(MaluStyle::class.java.classLoader?.getResourceAsStream("malu/$name")) { "malu/$name is missing" }
        return stream.use { it.readBytes().decodeToString() }
    }

    internal fun sha256(text: String): String = MessageDigest.getInstance("SHA-256").digest(text.toByteArray()).toHexString()
}

/** The modules that show on the dashboard. */
fun Library.cards(): List<Block> = enabled(BlockKind.MODULE).filterNot { MaluStyle.isSprite(it.content) }

/**
 * This library with the whole Malu style on: a part that is there but switched off goes on, a missing part comes from
 * [parts], and a part that is on stays as it is, so that the script never runs twice. A stylesheet or script from before
 * the style came in parts stands in for all the parts of its kind, which then are not added beside it, nor is the user's
 * own empty stylesheet.
 */
fun Library.withMaluStyle(parts: List<Block>): Library {
    var blocks = blocks
    val whole = { kind: BlockKind -> blocks.filter { it.kind == kind && it.part == null && MaluStyle.isMalu(it) } }
    for (part in parts) {
        val present = when {
            part.part == MaluStyle.OWN -> if (whole(BlockKind.STYLE).isNotEmpty()) continue else blocks.filter { it.part == MaluStyle.OWN }
            else -> blocks.filter { it.kind == part.kind && it.part == part.part } + whole(part.kind)
        }
        blocks = when {
            present.any { it.enabled } -> blocks
            present.isNotEmpty() -> blocks.map { if (it.id == present.first().id) it.copy(enabled = true) else it }
            else -> blocks + part
        }
    }
    return copy(blocks = blocks)
}
