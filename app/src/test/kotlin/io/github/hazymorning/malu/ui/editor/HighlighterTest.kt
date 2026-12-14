package io.github.hazymorning.malu.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import io.github.hazymorning.malu.data.BlockKind
import io.github.hazymorning.malu.data.DashboardLook
import io.github.hazymorning.malu.ui.theme.Dark
import io.github.hazymorning.malu.ui.theme.Light
import io.github.hazymorning.malu.ui.theme.Palette
import io.github.hazymorning.malu.ui.theme.settingsPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

class HighlighterTest {
    private val module = """<p class="temp">Living room {{ sensor.living_room_temperature }} °C</p><img src="{{ camera.door.entity_picture }}"><!-- door -->"""
    private val script = "const lamp = ha.state('light.desk'); if (lamp) ha.call('light.toggle', { brightness: 80 });"

    // The settings palettes, plain and in a dashboard's look, each with the app palette whose code colors they keep.
    private val palettes = listOf(
        settingsPalette(null, dark = false) to Light,
        settingsPalette(null, dark = true) to Dark,
        settingsPalette(
            DashboardLook(page = 0xFFF7F5F1.toInt(), surface = 0xFFEFEAE2.toInt(), raised = 0xFFFFFFFF.toInt(), ink = 0xFF1F1D1A.toInt(), inkMuted = 0xFF66615A.toInt(), radius = 24f, dark = false),
            dark = false,
        ) to Light,
        settingsPalette(
            DashboardLook(page = 0xFF1A1918.toInt(), surface = 0xFF252422.toInt(), raised = 0xFF312E2A.toInt(), ink = 0xFFE4DFD8.toInt(), inkMuted = 0xFF9C968D.toInt(), radius = 24f, dark = true),
            dark = true,
        ) to Dark,
    )

    private fun annotate(kind: BlockKind, code: String, palette: Palette): AnnotatedString =
        Highlighter.annotate(code, Highlighter.spans(kind, code), emptyList(), palette)

    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { style, range -> style.merge(range.item) }

    private fun AnnotatedString.hasPlaceholderBackground(index: Int) =
        getStringAnnotations(Highlighter.PLACEHOLDER_BACKGROUND, index, index + 1).isNotEmpty()

    private fun String.at(part: String, from: Int = 0): Int = indexOf(part, from).also { assertTrue("$part is missing", it >= 0) }

    private fun Color.lightness() = convert(ColorSpaces.Oklab).red

    private fun Color.chroma(): Float {
        val lab = convert(ColorSpaces.Oklab)
        return hypot(lab.green, lab.blue)
    }

    @Test
    fun tagsAndKeywordsAreHeavierThanTheText() {
        for ((palette, _) in palettes) {
            val html = annotate(BlockKind.MODULE, module, palette)
            val js = annotate(BlockKind.SCRIPT, script, palette)
            val tags = listOf(html.styleAt(module.at("<p")), html.styleAt(module.at("</p") + 2), js.styleAt(script.at("const")), js.styleAt(script.at("if")))
            for (tag in tags) {
                assertEquals(palette.ink, tag.color)
                assertEquals(FontWeight.SemiBold, tag.fontWeight)
            }
            val plain = listOf(html.styleAt(module.at("Living")), html.styleAt(module.at("=")), js.styleAt(script.at("lamp")), js.styleAt(script.at("(")), js.styleAt(script.at(".")))
            for (mark in plain) {
                assertEquals(Color.Unspecified, mark.color)
                assertNull(mark.fontWeight)
                for (tag in tags) assertNotEquals(tag, mark)
            }
            assertTrue("${palette.codeTag} is colored", palette.codeTag.chroma() < 0.03f)
        }
    }

    @Test
    fun punctuationStaysPlainAndOnlyTagsAndKeywordsAreHeavier() {
        val style = ".module { color: #333; margin: 0 auto; } /* note */"
        for ((kind, code) in listOf(BlockKind.SCRIPT to script, BlockKind.STYLE to style)) {
            for (span in Highlighter.spans(kind, code)) {
                val part = code.substring(span.start, span.end)
                assertTrue("$part has a span of its own", part.any { it.isLetterOrDigit() })
            }
        }
        for ((kind, code) in listOf(BlockKind.MODULE to module, BlockKind.SCRIPT to script, BlockKind.STYLE to style)) {
            for (range in annotate(kind, code, palettes.first().first).spanStyles) {
                assertNull(range.item.fontStyle)
                assertTrue(range.item.fontWeight == null || range.item.fontWeight == FontWeight.SemiBold)
            }
        }
    }

    @Test
    fun aLongDraftStaysPlainButKeepsItsProblems() {
        val line = "const lamp = ha.state('light.desk'); // {{ sensor.temp }}\n"
        val short = line.repeat(Highlighter.LIMIT / line.length)
        val long = short + line
        assertTrue(Highlighter.spans(BlockKind.SCRIPT, short).isNotEmpty())
        assertTrue(long.length > Highlighter.LIMIT)
        for (kind in BlockKind.entries) assertEquals(emptyList<Span>(), Highlighter.spans(kind, long))

        val at = long.lastIndexOf("light.desk")
        val problem = Diagnostic(at, at + "light.desk".length, Severity.ERROR, Issue.UNKNOWN_ENTITY, "light.desk")
        val palette = palettes.first().first
        val annotated = Highlighter.annotate(long, Highlighter.spans(BlockKind.SCRIPT, long), listOf(problem), palette)
        val underline = annotated.spanStyles.single()
        assertEquals(at, underline.start)
        assertEquals(problem.end, underline.end)
        assertEquals(TextDecoration.Underline, underline.item.textDecoration)
        assertEquals(palette.danger, underline.item.color)
        assertTrue(annotated.getStringAnnotations(Highlighter.PLACEHOLDER_BACKGROUND, 0, long.length).isEmpty())
    }

    @Test
    fun placeholdersLieOnASoftToneOfTheirOwn() {
        for ((palette, _) in palettes) {
            val html = annotate(BlockKind.MODULE, module, palette)
            val js = annotate(BlockKind.SCRIPT, script, palette)
            val placeholders = listOf("{{ sensor.living_room_temperature }}", "{{ camera.door.entity_picture }}").map { module.at(it) until module.at(it) + it.length }
            for (index in module.indices) {
                val inside = placeholders.any { index in it }
                assertEquals("${module[index]} at $index", inside, html.hasPlaceholderBackground(index))
                if (inside) assertEquals(palette.ink, html.styleAt(index).color)
            }
            val value = module.at("\"{{ camera")
            assertEquals(palette.codeString, html.styleAt(value).color)
            for (start in listOf(script.at("ha."), script.at("ha.", script.at("if")))) {
                for (index in start until start + 2) {
                    assertTrue(js.hasPlaceholderBackground(index))
                    assertEquals(palette.ink, js.styleAt(index).color)
                }
            }
            assertFalse(js.hasPlaceholderBackground(script.at("lamp")))
            assertFalse(js.hasPlaceholderBackground(script.at("state")))
            assertEquals(palette.ink, palette.codePlaceholder)
            assertTrue(abs(palette.accentSoft.lightness() - palette.surface.lightness()) >= 0.025f)
            assertTrue(palette.accentSoft.chroma() < 0.03f)
        }
    }

    private fun placeholderBackgrounds(kind: BlockKind, code: String): List<IntRange> =
        annotate(kind, code, palettes.first().first).getStringAnnotations(Highlighter.PLACEHOLDER_BACKGROUND, 0, code.length)
            .map { it.start until it.end }

    @Test
    fun theBackgroundFollowsThePlaceholdersAlone() {
        for ((kind, code) in listOf(BlockKind.MODULE to module, BlockKind.SCRIPT to script, BlockKind.STYLE to ".module { color: #333; }")) {
            val placeholders = Highlighter.spans(kind, code).filter { it.token == Token.PLACEHOLDER }.map { it.start until it.end }
            assertEquals(placeholders, placeholderBackgrounds(kind, code))
        }
    }

    @Test
    fun aPlaceholderStillBeingTypedLiesOnNoTone() {
        for (code in listOf("<p>{{ light.desk</p>\n<p>Rest</p>", "<p>{{ light.desk</p>\n<p>{{ sensor.temp }}</p>", "<p title=\"{{ light.desk\">Desk</p>")) {
            assertTrue(Highlighter.spans(BlockKind.MODULE, code).any { it.token == Token.PLACEHOLDER })
            assertEquals(emptyList<IntRange>(), placeholderBackgrounds(BlockKind.MODULE, code))
        }
        val whole = "<p>{{ light.desk }}</p>\n<p>{{\n  sensor.temp\n}}</p>"
        assertEquals(2, placeholderBackgrounds(BlockKind.MODULE, whole).size)
    }

    @Test
    fun stringsNumbersAttributesAndCommentsKeepTheirColors() {
        for ((palette, own) in palettes) {
            val html = annotate(BlockKind.MODULE, module, palette)
            val js = annotate(BlockKind.SCRIPT, script, palette)
            assertEquals(own.codeString, html.styleAt(module.at("\"temp\"")).color)
            assertEquals(own.codeAttribute, html.styleAt(module.at("class")).color)
            val comment = html.styleAt(module.at("door -->"))
            assertEquals(own.codeComment, comment.color)
            assertNull(comment.fontStyle)
            assertEquals(own.codeNumber, js.styleAt(script.at("80")).color)
            assertEquals(own.codeString, js.styleAt(script.at("'light.desk'")).color)
        }
    }
}
