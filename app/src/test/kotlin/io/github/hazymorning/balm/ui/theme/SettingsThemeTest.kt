package io.github.hazymorning.balm.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.colorspace.ColorSpaces
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.data.DashboardLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/** The screens above the dashboard wear the look its page declares, never blue, with corners like its cards. */
class SettingsThemeTest {
    // A calm dashboard by day and at night, as its page reports it.
    private val day = DashboardLook(
        page = 0xFFF7F5F1.toInt(),
        surface = 0xFFEFEAE2.toInt(),
        raised = 0xFFFFFFFF.toInt(),
        ink = 0xFF1F1D1A.toInt(),
        inkMuted = 0xFF66615A.toInt(),
        radius = 24f,
        dark = false,
    )
    private val night = DashboardLook(
        page = 0xFF1A1918.toInt(),
        surface = 0xFF252422.toInt(),
        raised = 0xFF312E2A.toInt(),
        ink = 0xFFE4DFD8.toInt(),
        inkMuted = 0xFF9C968D.toInt(),
        radius = 24f,
        dark = true,
    )

    private fun Color.lightness() = convert(ColorSpaces.Oklab).red

    /** How colorful a color is: none for a gray, much for a clear blue. */
    private fun Color.chroma(): Float {
        val lab = convert(ColorSpaces.Oklab)
        return hypot(lab.green, lab.blue)
    }

    private fun contrast(a: Color, b: Color) =
        (max(a.luminance(), b.luminance()) + 0.05f) / (min(a.luminance(), b.luminance()) + 0.05f)

    private fun assertApart(a: Color, b: Color) = assertTrue("$a and $b look alike", abs(a.lightness() - b.lightness()) >= 0.025f)

    /**
     * What is on or chosen, and the main action, take the ink on the page's tone, and so do the editor's tags and
     * placeholders; none of it is colored, least of all blue.
     */
    private fun assertMonochrome(palette: Palette) {
        assertEquals(palette.ink, palette.accent)
        assertEquals(palette.canvas, palette.onAccent)
        assertEquals(palette.ink, palette.onAccentSoft)
        assertEquals(palette.onToast, palette.toastAction)
        assertEquals(palette.inkMuted, palette.codeTag)
        assertEquals(palette.ink, palette.codePlaceholder)
        val neutral = listOf(palette.accent, palette.onAccent, palette.accentSoft, palette.onAccentSoft, palette.toastAction, palette.codeTag, palette.codePlaceholder)
        for (color in neutral) assertTrue("$color is colored", color.chroma() < 0.03f)
        assertApart(palette.accentSoft, palette.canvas)
        assertApart(palette.accentSoft, palette.surface)
    }

    /** The editor's other colors stay the app's own: red, green, orange and its quiet comments. */
    private fun assertOwnCodeColors(own: Palette, palette: Palette) {
        assertEquals(own.codeNumber, palette.codeNumber)
        assertEquals(own.codeString, palette.codeString)
        assertEquals(own.codeAttribute, palette.codeAttribute)
        assertEquals(own.codeComment, palette.codeComment)
    }

    @Test
    fun withoutALookTheSettingsKeepTheAppsOwnColorsInInk() {
        for ((dark, own) in listOf(false to Light, true to Dark)) {
            val palette = settingsPalette(null, dark)
            assertMonochrome(palette)
            assertOwnCodeColors(own, palette)
            assertTrue("the app's own accent is blue", own.accent.chroma() > 0.05f)
            assertTrue("the editor's own tags are blue", own.codeTag.chroma() > 0.05f)
            assertTrue("the editor's own placeholders are purple", own.codePlaceholder.chroma() > 0.05f)
            val unchanged = palette.copy(
                accent = own.accent,
                onAccent = own.onAccent,
                accentSoft = own.accentSoft,
                onAccentSoft = own.onAccentSoft,
                toastAction = own.toastAction,
                codeTag = own.codeTag,
                codePlaceholder = own.codePlaceholder,
            )
            assertEquals(own, unchanged)
        }
        assertEquals(BalmShapes, settingsShapes(null))
    }

    @Test
    fun aLookColorsTheSettingsInTheLightOrDarkItWasTakenIn() {
        for ((look, own) in listOf(day to Light, night to Dark)) {
            val palette = settingsPalette(look, look.dark)
            assertEquals(Color(look.page!!), palette.canvas)
            assertEquals(Color(look.surface!!), palette.surface)
            assertEquals(Color(look.raised!!), palette.raised)
            assertEquals(Color(look.ink!!), palette.ink)
            assertEquals(Color(look.inkMuted!!), palette.inkMuted)
            assertMonochrome(palette)
            // The sunken tone stands apart from what it lies on or holds.
            for (tone in listOf(palette.canvas, palette.surface, palette.raised)) assertApart(palette.sunken, tone)
            // The faint ink lies between the quieter one and the page, and is still read.
            assertTrue(palette.inkFaint.lightness() in min(palette.inkMuted.lightness(), palette.canvas.lightness())..max(palette.inkMuted.lightness(), palette.canvas.lightness()))
            assertTrue(contrast(palette.inkFaint, palette.canvas) >= 3f)
            assertTrue(contrast(palette.onToast, palette.toast) >= 4.5f)
            // Warnings, the editor's other colors and the way surfaces lift stay the app's own.
            assertEquals(look.dark, palette.isDark)
            assertEquals(own.cardElevation, palette.cardElevation)
            assertEquals(own.danger, palette.danger)
            assertEquals(own.dangerSoft, palette.dangerSoft)
            assertEquals(own.warning, palette.warning)
            assertOwnCodeColors(own, palette)
        }
    }

    @Test
    fun atNightWhatLiesSunkGoesBelowThePageAndWhatIsChosenLiftsAboveItsTrack() {
        // As in the app's own dark, where a field or the track of a choice lies below the page and the cards.
        assertTrue(Dark.sunken.lightness() < Dark.canvas.lightness())
        for (look in listOf(night, night.copy(raised = null, inkMuted = null))) {
            val palette = settingsPalette(look, dark = true)
            assertTrue(palette.sunken.lightness() < palette.canvas.lightness())
            assertTrue(palette.sunken.lightness() < palette.surface.lightness())
            // The chosen option, raised, is lighter than the track it lies in.
            assertTrue(palette.surface.lightness() < palette.raised.lightness())
            for (tone in listOf(palette.canvas, palette.surface, palette.raised)) assertApart(palette.sunken, tone)
        }
        // On a page that is black already, nothing lies below it; what is sunk lies between the page and the cards.
        val black = settingsPalette(night.copy(page = 0xFF000000.toInt(), surface = 0xFF201F1D.toInt(), raised = 0xFF2E2C29.toInt()), dark = true)
        assertTrue(black.sunken.lightness() > black.canvas.lightness())
        assertTrue(black.sunken.lightness() < black.surface.lightness())
        for (tone in listOf(black.canvas, black.surface, black.raised)) assertApart(black.sunken, tone)
        // By day it still lies a calm step from the cards toward the ink, below what lifts.
        val light = settingsPalette(day, dark = false)
        assertTrue(abs(light.sunken.lightness() - light.ink.lightness()) < abs(light.surface.lightness() - light.ink.lightness()))
        assertTrue(light.sunken.lightness() < light.surface.lightness())
        assertTrue(light.sunken.lightness() < light.raised.lightness())
    }

    @Test
    fun aLookWhoseInkCannotBeReadOnItsPageLeavesTheAppsColors() {
        // An ink as the page itself, or a dark design's page under the light design's ink, which it forgot to change.
        assertEquals(settingsPalette(null, dark = false), settingsPalette(day.copy(ink = day.page), dark = false))
        assertEquals(settingsPalette(null, dark = true), settingsPalette(night.copy(ink = day.ink), dark = true))
        // A contrast of 3 is the least that is still read: a gray of 2.9 on the day's page is not worn, one of 3.1 is.
        val faint = Color(0xFF909090)
        val readable = Color(0xFF8C8C8C)
        val page = Color(day.page!!)
        assertTrue(contrast(faint, page) < 3f && contrast(readable, page) > 3f)
        assertEquals(settingsPalette(null, dark = false), settingsPalette(day.copy(ink = faint.toArgb()), dark = false))
        val worn = settingsPalette(day.copy(ink = readable.toArgb()), dark = false)
        assertEquals(readable, worn.ink)
        assertEquals(page, worn.canvas)
    }

    @Test
    fun aLookTakenInTheOtherLightOrDarkIsNotWorn() {
        assertEquals(settingsPalette(null, dark = true), settingsPalette(day, dark = true))
        assertEquals(settingsPalette(null, dark = false), settingsPalette(night, dark = false))
    }

    @Test
    fun aLookWithoutAPageASurfaceOrAnInkLeavesTheAppsColors() {
        assertEquals(settingsPalette(null, dark = false), settingsPalette(day.copy(surface = null), dark = false))
        assertEquals(settingsPalette(null, dark = false), settingsPalette(day.copy(ink = null), dark = false))
        assertEquals(settingsPalette(null, dark = true), settingsPalette(night.copy(page = null), dark = true))
    }

    @Test
    fun whatALookLeavesOutComesFromIt() {
        val light = settingsPalette(day.copy(raised = null, inkMuted = null), dark = false)
        // By day, what lifts is lighter than the page and its cards; the quieter ink lies toward the page, still read.
        assertTrue(light.raised.lightness() > light.canvas.lightness())
        assertTrue(light.raised.lightness() > light.surface.lightness())
        assertTrue(light.inkMuted.lightness() > light.ink.lightness())
        assertTrue(contrast(light.inkMuted, light.canvas) >= 4.5f)
        // At night, what lifts is a calm step lighter than the cards.
        val dark = settingsPalette(night.copy(raised = null, inkMuted = null), dark = true)
        assertTrue(dark.raised.lightness() > dark.surface.lightness())
        assertApart(dark.raised, dark.surface)
        assertTrue(dark.inkMuted.lightness() < dark.ink.lightness())
        assertTrue(contrast(dark.inkMuted, dark.canvas) >= 4.5f)
        for (palette in listOf(light, dark)) {
            for (tone in listOf(palette.canvas, palette.surface, palette.raised)) assertApart(palette.sunken, tone)
        }
    }

    @Test
    fun cardsAsThePageStillStandOutByTheirTone() {
        val palette = settingsPalette(night.copy(surface = night.page), dark = true)
        assertApart(palette.surface, palette.canvas)
        assertTrue(palette.surface.lightness() > palette.canvas.lightness())
    }

    @Test
    fun cornersFollowTheCardsRadius() {
        val shapes = settingsShapes(24f)
        assertEquals(RoundedCornerShape(24.dp), shapes.large)
        assertEquals(RoundedCornerShape(20.dp), shapes.medium)
        assertEquals(RoundedCornerShape(14.dp), shapes.small)
        assertEquals(RoundedCornerShape(10.dp), shapes.extraSmall)
        assertEquals(RoundedCornerShape(30.dp), shapes.extraLarge)
        // Square cards hold square parts; the smallest keep a hint of a curve.
        val square = settingsShapes(0f)
        assertEquals(RoundedCornerShape(0.dp), square.large)
        assertEquals(RoundedCornerShape(0.dp), square.small)
        assertEquals(RoundedCornerShape(4.dp), square.extraSmall)
        assertEquals(RoundedCornerShape(6.dp), square.extraLarge)
        // A radius beyond reason would make a capsule of a tall card.
        assertEquals(RoundedCornerShape(48.dp), settingsShapes(999f).large)
        assertEquals(RoundedCornerShape(48.dp), settingsShapes(33554400f).large)
    }

    @Test
    fun aFieldKeepsItsOwnCornersWhereTheAppsOwnApply() {
        // Outside the settings, as in the onboarding and the rename dialog of the edit mode, and in the settings
        // where the dashboard names no radius.
        assertEquals(RoundedCornerShape(18.dp), FieldShape)
        assertEquals(FieldShape, fieldShape(BalmShapes))
        assertEquals(FieldShape, fieldShape(settingsShapes(null)))
        // Where it names one, a field has the corners of what lies in its cards.
        assertEquals(RoundedCornerShape(20.dp), fieldShape(settingsShapes(24f)))
        assertEquals(RoundedCornerShape(0.dp), fieldShape(settingsShapes(0f)))
    }
}
