package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.Block
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.FontFile
import io.github.hazymorning.malu.data.Library
import io.github.hazymorning.malu.ha.EntitySnapshot
import io.github.hazymorning.malu.ha.EntityState
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.Serializable

/**
 * Space taken by system bars and cutouts, in CSS pixels. [bar] is the part at the bottom taken by navigation buttons,
 * which a page may color, and 0 with gesture navigation; [room] is the part of [bottom] kept for the settings button.
 * [edgeLeft] and [edgeRight] are the side edges where the system takes a swipe as its back gesture, 0 with buttons.
 */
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

/** The user's fonts, and the family chosen for the whole dashboard, if any. */
class PageFonts(val faces: List<FontFile> = emptyList(), val chosen: String? = null)

class Page(
    val html: String,
    val scripts: Map<String, String>,
    val states: Map<String, EntityState>,
    val missing: Set<String>,
    /** A hash of everything the page shows, to tell whether a rebuilt page would differ. */
    val fingerprint: Int,
    /** The module IDs in order, and a hash of the content that ignores this order. */
    val modules: List<String>,
    val content: Int,
    /** A draft's preview in the editor, which runs actions only after a tap. */
    val preview: Boolean,
    /** The page brings storage from the dashboard's former address along. */
    val carries: Boolean = false,
)

object PageBuilder {
    const val HOST = "malu.localhost"
    const val ORIGIN = "https://$HOST"
    const val SCRIPT_PATH = "/_malu/script/"
    const val FONT_PATH = "/_malu/font/"
    const val CABIN_PATH = "/_malu/cabin.woff2"

    /** The font that comes with the app, for any dashboard: the Malu style's, served at [CABIN_PATH]. */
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

    /** The page as it would look with [draft] in place of its saved version. */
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
        // Modules travel as JSON and are parsed in the page; with "<" escaped, no module can end the script element.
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
            // A font is fetched only once text needs it, after the modules are drawn; asked for here, it is there by then.
            for (font in preloads(styles, fonts)) {
                append("<link rel=\"preload\" href=\"").append(escape(font)).append("\" as=\"font\" crossorigin>\n")
            }
            append("<link rel=\"stylesheet\" href=\"/_malu/base.css\">\n")
            // Inline, so that relative URLs in stylesheets resolve against the page and reach Home Assistant.
            for (style in styles) {
                append("<style data-stylesheet=\"").append(escape(style.name)).append("\">\n")
                    .append(styleEnd.replace(style.content) { "<\\/" + it.value.substring(2) }).append("\n</style>\n")
            }
            append("<script id=\"malu-boot\" type=\"application/json\">").append(boot).append("</script>\n")
            append("<script src=\"/_malu/runtime.js\"></script>\n")
            // IDs come from backups and library files too, so they are escaped as names are; the browser reads them back whole.
            for (script in scripts) {
                append("<script defer src=\"").append(SCRIPT_PATH).append(escape(script.id)).append(".js?v=")
                    .append(script.content.hashCode().toUInt()).append("\" data-script=\"").append(escape(script.name))
                    .append("\"></script>\n")
            }
            append("</head>\n<body>\n<main class=\"board\" data-malu-root>\n")
            // A module's name may come from a device or an area, as a card's from the card picker does; on the page, where
            // it labels the module while editing, it never becomes a placeholder.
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

    /**
     * The page as served for load number [load]. The runtime sends the number with every message, so that the app
     * can ignore a page that was replaced. The page the app is [opening] with appears whole and at once, with no
     * fade of its own: the system's start screen uncovers it.
     */
    fun forLoad(html: String, load: Int, opening: Boolean = false): String =
        html.replaceFirst(LOAD_MARK, "<meta name=\"malu-load\" content=\"$load\"${if (opening) OPENING_MARK else ""}>")

    /**
     * The user's fonts under their own names; the chosen one becomes the page's font and var(--malu-font). Cabin, which
     * comes with the app, needs no file of the user's: chosen, it comes from the app, unless the user has a family of
     * that name.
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

    /** The fonts the page's text uses: the chosen font's upright faces, or else Cabin where a stylesheet brings it. */
    private fun preloads(styles: List<Block>, fonts: PageFonts): List<String> = when (val family = fonts.chosen) {
        null -> if (styles.any { CABIN_PATH in it.content }) listOf(CABIN_PATH) else emptyList()
        CABIN if fonts.faces.none { it.family == CABIN } -> listOf(CABIN_PATH)
        else -> fonts.faces.filter { it.family == family && !it.italic }.map { FONT_PATH + it.id + '.' + it.format }
    }

    // A font's name comes from its file: every character that could end the string, the rule or the style is escaped.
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
