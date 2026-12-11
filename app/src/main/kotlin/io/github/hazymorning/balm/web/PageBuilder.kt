package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.Block
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.FontFile
import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.ha.EntitySnapshot
import io.github.hazymorning.balm.ha.EntityState
import io.github.hazymorning.balm.ha.HaJson
import io.github.hazymorning.balm.ui.theme.SETTINGS_PATH
import kotlinx.serialization.Serializable
import kotlinx.serialization.builtins.MapSerializer
import kotlinx.serialization.builtins.serializer

/**
 * Space taken by system bars and cutouts, in CSS pixels; [bar] is the part at the bottom where the phone shows buttons
 * of its own, which a page may give a tone of its own, and none where a gesture line takes their place.
 */
data class Insets(val top: Int = 0, val right: Int = 0, val bottom: Int = 0, val left: Int = 0, val bar: Int = 0)

/** The user's fonts for a page, and the family chosen for the whole dashboard, if any. */
class PageFonts(val faces: List<FontFile> = emptyList(), val chosen: String? = null)

/** A document for the dashboard WebView, with the scripts it links to. */
class Page(
    val html: String,
    val scripts: Map<String, String>,
    val states: Map<String, EntityState>,
    val missing: Set<String>,
    /** What the page shows, to tell whether a rebuilt page would differ. */
    val fingerprint: Int,
    /** The modules in their order, and what the page shows apart from that order. */
    val modules: List<String> = emptyList(),
    val content: Int = fingerprint,
)

object PageBuilder {
    const val HOST = "balm.localhost"
    const val ORIGIN = "https://$HOST"
    const val SCRIPT_PATH = "/_balm/script/"
    private const val LOAD_MARK = "<meta name=\"balm-load\" content=\"0\">"

    /** The dashboard; it ends on the way into the app's [settings], under that name, when there is one. */
    fun dashboard(
        library: Library,
        snapshot: EntitySnapshot,
        insets: Insets,
        language: String,
        fonts: PageFonts = PageFonts(),
        settings: String? = null,
    ): Page = build(
        styles = library.enabled(BlockKind.STYLE),
        modules = library.enabled(BlockKind.MODULE),
        scripts = library.enabled(BlockKind.SCRIPT),
        snapshot = snapshot,
        insets = insets,
        language = language,
        preview = false,
        fonts = fonts,
        settings = settings,
    )

    /** The page as it would look with [draft] in place of its saved version. */
    fun preview(library: Library, draft: Block, snapshot: EntitySnapshot, language: String, fonts: PageFonts = PageFonts()): Page {
        fun list(kind: BlockKind): List<Block> = when {
            draft.kind != kind -> library.enabled(kind)
            kind == BlockKind.MODULE -> listOf(draft)
            else -> library.of(kind).filter { it.enabled || it.id == draft.id }.map { if (it.id == draft.id) draft else it }
                .ifEmpty { listOf(draft) }
        }
        return build(list(BlockKind.STYLE), list(BlockKind.MODULE), list(BlockKind.SCRIPT), snapshot, Insets(), language, true, fonts, null)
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
        settings: String?,
    ): Page {
        // Modules travel as data and are parsed one by one in the page; no "<" in it can end the script element.
        val boot = HaJson.encodeToString(
            Boot.serializer(),
            Boot(snapshot.entities, snapshot.missing.sorted(), modules.map { it.content }, preview),
        ).replace("<", "\\u003c")
        val html = buildString {
            append("<!doctype html>\n<html lang=\"").append(escape(language)).append("\">\n<head>\n")
            append("<meta charset=\"utf-8\">\n")
            append(LOAD_MARK).append("\n")
            append("<meta name=\"viewport\" content=\"width=device-width, initial-scale=1, viewport-fit=cover\">\n")
            append("<style id=\"balm-insets\">").append(insetsCss(insets)).append("</style>\n")
            if (fonts.faces.isNotEmpty() || fonts.chosen != null) append("<style id=\"balm-fonts\">").append(fontsCss(fonts)).append("</style>\n")
            append("<link rel=\"stylesheet\" href=\"/_balm/base.css\">\n")
            // Inline, relative URLs in stylesheets resolve against the page and so reach Home Assistant.
            for (style in styles) {
                append("<style data-stylesheet=\"").append(escape(style.name)).append("\">\n")
                    .append(styleEnd.replace(style.content) { "<\\/" + it.value.substring(2) }).append("\n</style>\n")
            }
            append("<script id=\"balm-boot\" type=\"application/json\">").append(boot).append("</script>\n")
            append("<script src=\"/_balm/runtime.js\"></script>\n")
            for (script in scripts) {
                append("<script defer src=\"").append(SCRIPT_PATH).append(script.id).append(".js?v=")
                    .append(script.content.hashCode().toUInt()).append("\" data-script=\"").append(escape(script.name))
                    .append("\"></script>\n")
            }
            append("</head>\n<body>\n<main class=\"board\" data-balm-root>\n")
            for (module in modules) {
                append("<section class=\"module\" id=\"module-").append(module.id).append("\" data-module=\"")
                    .append(escape(module.name)).append("\"></section>\n")
            }
            append("</main>\n")
            if (settings != null) {
                append("<footer class=\"balm-end\" id=\"balm-end\"><button type=\"button\" data-balm-settings>")
                    .append("<svg viewBox=\"0 0 24 24\" aria-hidden=\"true\"><path d=\"").append(SETTINGS_PATH).append("\"/></svg>")
                    .append("<span>").append(escape(settings)).append("</span></button></footer>\n")
            }
            append("</body>\n</html>\n")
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
        )
    }

    /**
     * The page as it is served for load [load]. Every document the WebView loads gets the number, also after a
     * reload or a link within the page, and the runtime sends it along, so that the app can tell its pages apart.
     */
    fun forLoad(html: String, load: Int): String =
        html.replaceFirst(LOAD_MARK, "<meta name=\"balm-load\" content=\"$load\">")

    const val FONT_PATH = "/_balm/font/"

    /**
     * The user's fonts under their own names, for every stylesheet; the chosen one is the page's font and
     * var(--balm-font), which the Home style follows.
     */
    fun fontsCss(fonts: PageFonts): String = buildString {
        for (face in fonts.faces) {
            append("@font-face{font-family:").append(cssString(face.family))
                .append(";src:url(\"").append(FONT_PATH).append(face.id).append('.').append(face.format)
                .append("\") format(\"").append(FORMATS[face.format] ?: face.format).append("\");font-weight:").append(face.weight)
                .append(";font-style:").append(if (face.italic) "italic" else "normal").append(";font-display:block}")
        }
        fonts.chosen?.let { family ->
            append(":root{--balm-font:").append(cssString(family)).append(";font-family:").append(cssString(family))
                .append(",system-ui,sans-serif}")
        }
    }

    private fun cssString(text: String) =
        "\"" + text.replace("\\", "\\\\").replace("\"", "\\\"").replace("<", "\\3c ").replace("\n", " ") + "\""

    private val FORMATS = mapOf("ttf" to "truetype", "otf" to "opentype", "woff" to "woff", "woff2" to "woff2")

    fun insetsCss(insets: Insets) =
        ":root{--balm-inset-top:${insets.top}px;--balm-inset-right:${insets.right}px;" +
            "--balm-inset-bottom:${insets.bottom}px;--balm-inset-left:${insets.left}px;--balm-bar-bottom:${insets.bar}px}"

    private fun escape(text: String) = text.replace("&", "&amp;").replace("\"", "&quot;").replace("<", "&lt;")

    private val styleEnd = Regex("</style", RegexOption.IGNORE_CASE)

    @Serializable
    private class Boot(
        @Serializable(with = StatesSerializer::class) val states: Map<String, EntityState>,
        val missing: List<String>,
        val modules: List<String>,
        val preview: Boolean,
    )

    private object StatesSerializer : kotlinx.serialization.KSerializer<Map<String, EntityState>> by
        MapSerializer(String.serializer(), EntityState.serializer())
}
