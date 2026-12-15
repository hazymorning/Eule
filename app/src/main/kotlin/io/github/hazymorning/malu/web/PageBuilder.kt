package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.ha.EntitySnapshot
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.Serializable

data class Insets(
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
    val left: Int = 0,
    val bar: Int = 0,
    val room: Int = 0,
    val edgeLeft: Int = 0,
    val edgeRight: Int = 0,
)

class PageFonts(val faces: List<FontFile> = emptyList(), val chosen: String? = null)

class Page(
    val html: String,
    val scripts: Map<String, String>,
    val states: Map<String, EntityState>,
    val missing: Set<String>,
    val fingerprint: Int,
    val modules: List<String>,
    val content: Int,
    /** A draft's preview in the editor, which runs actions only after a tap. */
    val preview: Boolean,
    val carries: Boolean = false,
)

object PageBuilder {
    const val HOST = "malu.localhost"
    const val ORIGIN = "https://$HOST"
    const val SCRIPT_PATH = "/_malu/script/"
    const val FONT_PATH = "/_malu/font/"
    const val CABIN_PATH = "/_malu/cabin.woff2"

    /** The font that comes with the app, for any dashboard: the Malu style's. */
    const val CABIN = "Cabin"
    private const val LOAD_MARK = "<meta name=\"malu-load\" content=\"0\">"
    private const val OPENING_MARK = " data-opening"

    /** [carry]: what the page puts into its storage where that holds nothing under the key yet. */
    fun dashboard(
        library: Library,
        snapshot: EntitySnapshot,
        insets: Insets,
        language: String,
        fonts: PageFonts = PageFonts(),
        carry: Map<String, String> = emptyMap(),
    ): Page = build(
        styles = library.enabled(BlockKind.STYLE),
        modules = library.enabled(BlockKind.MODULE),
        scripts = library.enabled(BlockKind.SCRIPT),
        snapshot = snapshot,
        insets = insets,
        language = language,
        preview = false,
        fonts = fonts,
        carry = carry,
    )

    fun preview(library: Library, draft: Block, snapshot: EntitySnapshot, language: String, fonts: PageFonts = PageFonts()): Page {
        fun list(kind: BlockKind): List<Block> = when {
            draft.kind != kind -> library.enabled(kind)
            kind == BlockKind.MODULE -> listOf(draft)
            else -> library.of(kind).filter { it.enabled || it.id == draft.id }.map { if (it.id == draft.id) draft else it }
                .ifEmpty { listOf(draft) }
        }
        return build(list(BlockKind.STYLE), list(BlockKind.MODULE), list(BlockKind.SCRIPT), snapshot, Insets(), language, true, fonts)
    }

    private fun build(
        styles: List<Block>,
        modules: List<Block>,
        scripts: List<Block>,
        snapshot: EntitySnapshot,
        insets: Insets,
        language: String,
        preview: Boolean,
        fonts: PageFonts,
        carry: Map<String, String> = emptyMap(),
    ): Page {
        val boot = HaJson.encodeToString(
            Boot.serializer(),
            Boot(snapshot.entities, snapshot.missing.sorted(), modules.map { it.content }, preview, carry.ifEmpty { null }),
        ).replace("<", "\\u003c")
        val html = buildString {
            append("<!doctype html>\n<html lang=\"").append(escape(language)).append("\">\n<head>\n")
            append("<meta charset=\"utf-8\">\n")
            append(LOAD_MARK).append("\n")
            append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">\n")
            append("<style id=\"malu-insets\">").append(insetsCss(insets)).append("</style>\n")
            if (fonts.faces.isNotEmpty() || fonts.chosen != null) append("<style id=\"malu-fonts\">").append(fontsCss(fonts)).append("</style>\n")
            for (font in preloads(styles, fonts)) {
                append("<link rel=\"preload\" href=\"").append(escape(font)).append("\" as=\"font\" crossorigin>\n")
            }
            append("<link rel=\"stylesheet\" href=\"/_malu/base.css\">\n")
            for (style in styles) {
                append("<style data-stylesheet=\"").append(escape(style.name)).append("\">\n")
                    .append(styleEnd.replace(style.content) { "<\\/" + it.value.substring(2) }).append("\n</style>\n")
            }
            append("<script id=\"malu-boot\" type=\"application/json\">").append(boot).append("</script>\n")
            append("<script src=\"/_malu/runtime.js\"></script>\n")
            for (script in scripts) {
                append("<script defer src=\"").append(SCRIPT_PATH).append(escape(script.id)).append(".js?v=")
                    .append(script.content.hashCode().toUInt()).append("\" data-script=\"").append(escape(script.name))
                    .append("\"></script>\n")
            }
            append("</head>\n<body>\n<main class=\"board\" data-malu-root>\n")
            for (module in modules) {
                append("<section class=\"module\" id=\"module-").append(escape(module.id)).append("\" data-module=\"")
                    .append(escape(module.name).replace(braces, "{\u200B")).append("\"></section>\n")
            }
            append("</main>\n</body>\n</html>\n")
        }
        val shown = styles + modules + scripts
        val print = { blocks: List<Block> -> blocks.map { Triple(it.id, it.name, it.content) } }
        return Page(
            html = html,
            scripts = scripts.associate { it.id to it.content },
            states = snapshot.entities,
            missing = snapshot.missing,
            fingerprint = (print(shown) to language to fontsCss(fonts)).hashCode(),
            modules = modules.map { it.id },
            content = (listOf(print(styles), print(modules.sortedBy { it.id }), print(scripts)) to language to fontsCss(fonts)).hashCode(),
            preview = preview,
            carries = carry.isNotEmpty(),
        )
    }

    fun forLoad(html: String, load: Int, opening: Boolean = false): String =
        html.replaceFirst(LOAD_MARK, "<meta name=\"malu-load\" content=\"$load\"${if (opening) OPENING_MARK else ""}>")

    /**
     * The user's fonts under their own names; the chosen one becomes the page's font and var(--malu-font). Cabin,
     * chosen, comes with the app, unless the user has a family of that name.
     */
    private fun fontsCss(fonts: PageFonts): String = buildString {
        if (fonts.chosen == CABIN && fonts.faces.none { it.family == CABIN }) {
            append("@font-face{font-family:\"").append(CABIN).append("\";src:url(\"").append(CABIN_PATH)
                .append("\") format(\"woff2\");font-weight:400 700;font-display:block}")
        }
        for (face in fonts.faces) {
            append("@font-face{font-family:").append(cssString(face.family))
                .append(";src:url(\"").append(FONT_PATH).append(face.id).append('.').append(face.format)
                .append("\") format(\"").append(FORMATS[face.format] ?: face.format).append("\");font-weight:").append(face.weight)
                .append(";font-style:").append(if (face.italic) "italic" else "normal").append(";font-display:block}")
        }
        fonts.chosen?.let { family ->
            append(":root{--malu-font:").append(cssString(family)).append(";font-family:").append(cssString(family))
                .append(",system-ui,sans-serif}")
        }
    }

    private fun preloads(styles: List<Block>, fonts: PageFonts): List<String> = when (val family = fonts.chosen) {
        null -> if (styles.any { CABIN_PATH in it.content }) listOf(CABIN_PATH) else emptyList()
        CABIN if fonts.faces.none { it.family == CABIN } -> listOf(CABIN_PATH)
        else -> fonts.faces.filter { it.family == family && !it.italic }.map { FONT_PATH + it.id + '.' + it.format }
    }

    private fun cssString(text: String) = buildString {
        append('"')
        for (char in text) {
            when {
                char == '"' || char == '\\' || char == '<' || char.code < 0x20 || char.code == 0x7f ||
                    char == '\u2028' || char == '\u2029' -> append('\\').append(char.code.toString(16)).append(' ')
                else -> append(char)
            }
        }
        append('"')
    }

    private val FORMATS = mapOf("ttf" to "truetype", "otf" to "opentype", "woff" to "woff", "woff2" to "woff2")

    // The settings button steps aside while a popup is open, so popups keep no room for it.
    fun insetsCss(insets: Insets) =
        ":root{--malu-inset-top:${insets.top}px;--malu-inset-right:${insets.right}px;" +
            "--malu-inset-bottom:${insets.bottom}px;--malu-inset-left:${insets.left}px;--malu-bar-bottom:${insets.bar}px;" +
            "--malu-edge-left:${insets.edgeLeft}px;--malu-edge-right:${insets.edgeRight}px}" +
            "[popover]{--malu-inset-bottom:${insets.bottom - insets.room}px}"

    private fun escape(text: String) = text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private val styleEnd = Regex("</style", RegexOption.IGNORE_CASE)

    private val braces = Regex("""\{(?=\{)""")

    @Serializable
    private class Boot(
        val states: Map<String, EntityState>,
        val missing: List<String>,
        val modules: List<String>,
        val preview: Boolean,
        val carry: Map<String, String>? = null,
    )
}
