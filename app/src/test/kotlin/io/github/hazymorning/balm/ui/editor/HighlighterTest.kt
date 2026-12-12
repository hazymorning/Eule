package io.github.hazymorning.balm.ui.editor

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import io.github.hazymorning.balm.data.BlockKind
import io.github.hazymorning.balm.data.DashboardLook
import io.github.hazymorning.balm.ui.theme.Dark
import io.github.hazymorning.balm.ui.theme.Light
import io.github.hazymorning.balm.ui.theme.Palette
import io.github.hazymorning.balm.ui.theme.settingsPalette
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot

/** The editor's marks in the settings, where they have no hue: tags, punctuation and placeholders still stand apart. */
class HighlighterTest {
    private val module = """<p class="temp">Living room {{ sensor.living_room_temperature }} °C</p><img src="{{ camera.door.entity_picture }}"><!-- door -->"""
    private val script = "const lamp = ha.state('light.desk'); if (lamp) ha.call('light.toggle', { brightness: 80 });"

    // The settings in the app's own light and dark, and in a calm dashboard's look by day and at night, each with the
    // app's own palette whose other colors they keep.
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

    /** How the character at [index] is drawn: each style on it, a later one over an earlier one. */
    private fun AnnotatedString.styleAt(index: Int): SpanStyle =
        spanStyles.filter { index >= it.start && index < it.end }.fold(SpanStyle()) { style, range -> style.merge(range.item) }

    private fun AnnotatedString.liesOnGround(index: Int) = getStringAnnotations(Highlighter.GROUND, index, index + 1).isNotEmpty()

    private fun String.at(part: String, from: Int = 0): Int = indexOf(part, from).also { assertTrue("$part is missing", it >= 0) }

    private fun Color.lightness() = convert(ColorSpaces.Oklab).red

    private fun Color.chroma(): Float {
        val lab = convert(ColorSpaces.Oklab)
        return hypot(lab.green, lab.blue)
    }

    @Test
    fun tagsAndKeywordsAreHeavierThanTheTextAndApartFromThePunctuation() {
        for ((palette, _) in palettes) {
            val html = annotate(BlockKind.MODULE, module, palette)
            val js = annotate(BlockKind.SCRIPT, script, palette)
            val tags = listOf(html.styleAt(module.at("<p")), html.styleAt(module.at("</p") + 2), js.styleAt(script.at("const")), js.styleAt(script.at("if")))
            val punctuation = listOf(html.styleAt(module.at("=")), js.styleAt(script.at("(")), js.styleAt(script.at(".")))
            for (tag in tags) {
                assertEquals(palette.ink, tag.color)
                assertEquals(FontWeight.SemiBold, tag.fontWeight)
            }
            for (mark in punctuation) {
                assertEquals(palette.inkMuted, mark.color)
                assertNull(mark.fontWeight)
                for (tag in tags) assertNotEquals(tag, mark)
            }
            // The text around them has no mark of its own: the editor draws it in the ink, at its usual weight.
            val text = html.styleAt(module.at("Living"))
            assertEquals(Color.Unspecified, text.color)
            assertNull(text.fontWeight)
            assertNull(js.styleAt(script.at("lamp")).fontWeight)
            for (color in listOf(palette.codeTag, palette.codePunctuation)) assertTrue("$color is colored", color.chroma() < 0.03f)
        }
    }

    @Test
    fun placeholdersLieOnASoftToneOfTheirOwn() {
        for ((palette, _) in palettes) {
            val html = annotate(BlockKind.MODULE, module, palette)
            val js = annotate(BlockKind.SCRIPT, script, palette)
            val placeholders = listOf("{{ sensor.living_room_temperature }}", "{{ camera.door.entity_picture }}").map { module.at(it) until module.at(it) + it.length }
            for (index in module.indices) {
                val inside = placeholders.any { index in it }
                assertEquals("${module[index]} at $index", inside, html.liesOnGround(index))
                if (inside) assertEquals(palette.ink, html.styleAt(index).color)
            }
            // The quotes of the value around a placeholder stay a string's.
            val value = module.at("\"{{ camera")
            assertEquals(palette.codeString, html.styleAt(value).color)
            for (start in listOf(script.at("ha."), script.at("ha.", script.at("if")))) {
                for (index in start until start + 2) {
                    assertTrue(js.liesOnGround(index))
                    assertEquals(palette.ink, js.styleAt(index).color)
                }
            }
            assertFalse(js.liesOnGround(script.at("lamp")))
            assertFalse(js.liesOnGround(script.at("state")))
            // In the ink, as the text is, they stand apart by the tone the editor lays under them, the soft one of the
            // accent, apart from the surface the code lies on and without a hue.
            assertEquals(palette.ink, palette.codePlaceholder)
            assertTrue(abs(palette.accentSoft.lightness() - palette.surface.lightness()) >= 0.025f)
            assertTrue(palette.accentSoft.chroma() < 0.03f)
        }
    }

    private fun grounds(kind: BlockKind, code: String): List<IntRange> =
        annotate(kind, code, palettes.first().first).getStringAnnotations(Highlighter.GROUND, 0, code.length).map { it.start until it.end }

    @Test
    fun theGroundFollowsThePlaceholdersAlone() {
        for ((kind, code) in listOf(BlockKind.MODULE to module, BlockKind.SCRIPT to script, BlockKind.STYLE to ".module { color: #333; }")) {
            val placeholders = Highlighter.spans(kind, code).filter { it.token == Token.PLACEHOLDER }.map { it.start until it.end }
            assertEquals(placeholders, grounds(kind, code))
        }
    }

    @Test
    fun aPlaceholderStillBeingTypedLiesOnNoTone() {
        // It runs on to the end of the code, or to the close of the next placeholder, and would cover all between.
        for (code in listOf("<p>{{ light.desk</p>\n<p>Rest</p>", "<p>{{ light.desk</p>\n<p>{{ sensor.temp }}</p>", "<p title=\"{{ light.desk\">Desk</p>")) {
            assertTrue(Highlighter.spans(BlockKind.MODULE, code).any { it.token == Token.PLACEHOLDER })
            assertEquals(emptyList<IntRange>(), grounds(BlockKind.MODULE, code))
        }
        // Once whole, it does, also where the page reads one around a line break.
        val whole = "<p>{{ light.desk }}</p>\n<p>{{\n  sensor.temp\n}}</p>"
        assertEquals(2, grounds(BlockKind.MODULE, whole).size)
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
            assertEquals(FontStyle.Italic, comment.fontStyle)
            assertEquals(own.codeNumber, js.styleAt(script.at("80")).color)
            assertEquals(own.codeString, js.styleAt(script.at("'light.desk'")).color)
        }
    }
}
