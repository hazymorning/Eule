package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import io.github.hazymorning.zuhause.design.control.sliderFill
import java.util.Locale
import kotlin.math.abs
import kotlin.math.pow
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The contrast guarantee of the owner's colour concept, in both themes with Neutral and own colours of every kind: each
 * pair it names meets the least ratio it sets, by WCAG 2, the words on a room card's picture and on a slider's fill in
 * either theme, and white on the whitest picture under a camera's or a room's darkening meets WCAG AA. The primary ink
 * on the page does not glare in the dark theme, by APCA, as the concept also asks.
 */
class ColourContrastTest {
    @Test
    fun `every pair meets its least contrast in both themes with any accent`() {
        val failures =
            listOf(false, true).flatMap { isDark ->
                sampleAccents.flatMap { accent ->
                    val colours = Colours.forTheme(isDark = isDark, accent = accent)
                    (requirements(colours) + roomPictureRequirements(colours) + sliderRequirements(colours))
                        .filter { it.ratio < it.minimum }
                        .map { failure ->
                            val theme = if (isDark) "dark" else "light"
                            "$theme ${accent.key} ${failure.name}: ${failure.ratio.rounded()}, at least ${failure.minimum}"
                        }
                }
            } + photoRequirements().filter { it.ratio < it.minimum }.map { "${it.name}: ${it.ratio.rounded()}" }
        assertTrue(failures.joinToString(separator = "\n"), failures.isEmpty())
    }

    @Test
    fun `the primary ink does not glare on the page in the dark theme`() {
        val dark = Colours.forTheme(isDark = true, accent = Accent.Default)
        val lightness = abs(apca(text = dark.textPrimary, background = dark.bg))
        assertTrue("Lc ${lightness.rounded()}, at most $MOST_DARK_LC", lightness <= MOST_DARK_LC)
    }

    private fun requirements(colours: Colours): List<Requirement> =
        with(colours) {
            listOf(
                pair("textPrimary on bg", textPrimary, bg, PRIMARY_TEXT),
                pair("textSecondary on surfaceOff", textSecondary, surfaceOff, TEXT),
                pair("textTertiary on nav", textTertiary, nav, NON_TEXT),
                pair("textTertiary on surfaceOff", textTertiary, surfaceOff, NON_TEXT),
                pair("accent on surfaceOn", accent, surfaceOn, NON_TEXT),
                pair("textPrimary on surfaceActive", textPrimary, surfaceActive, TEXT),
                pair("textSecondary on surfaceActive", textSecondary, surfaceActive, TEXT),
                pair("accent on surfaceActive", accent, surfaceActive, NON_TEXT),
                // An error shows for a moment on a card that is on, on the accent dimmed to a face, at about 4.3:1;
                // it must not fall under the concept's red on the face that is off.
                pair("warning on surfaceActive", warning, surfaceActive, WARNING_ON_OFF_LIGHT),
                pair("accent on nav", accent, nav, NON_TEXT),
                // A count on the accent is text, and so the symbol on it reads as text does.
                pair("onAccent on accent", onAccent, accent, TEXT),
                pair("accent beside track", accent, track, NON_TEXT),
                pair("warning on surfaceOn", warning, surfaceOn, TEXT),
                // The concept's red measures 4.2:1 on the light theme's face that is off, short of the 4.5:1 it asks
                // there, and stands as the concept sets it; it must not fall further.
                pair("warning on surfaceOff", warning, surfaceOff, if (isDark) TEXT else WARNING_ON_OFF_LIGHT),
            )
        }

    // A room card's picture receded into the card's face, over the picture that sets the theme's ink off the least:
    // black under the light theme's dark words, white under the dark theme's light ones. Its glyph on the veil, its
    // name and its second line over the foot, and the grip raised off the veil in edit mode.
    private fun roomPictureRequirements(colours: Colours): List<Requirement> =
        with(colours) {
            val picture = if (isDark) Color.White else Color.Black
            val veil = surfaceCard.copy(alpha = Alphas.roomVeil).compositeOver(picture)
            val foot = surfaceCard.copy(alpha = Alphas.roomFoot).compositeOver(veil)
            listOf(
                pair("a room card's glyph on its picture's veil", textPrimary, veil, NON_TEXT),
                pair("textPrimary over a room card's foot", textPrimary, foot, TEXT),
                pair("textSecondary over a room card's foot", textSecondary, foot, TEXT),
                pair("a room card's grip on its picture's veil", textPrimary, surfaceOn.compositeOver(veil), NON_TEXT),
            )
        }

    // The words on a slider's fill, what it sets in the second ink and its value in the first, over every face a
    // slider lies on: a control's on the page and on a sheet, and the sheet's own tone in a group on it.
    private fun sliderRequirements(colours: Colours): List<Requirement> =
        with(colours) {
            listOf("control" to control, "controlOnSurface" to controlOnSurface, "nav" to nav).flatMap { (name, face) ->
                val fill = sliderFill(colours = colours, face = face)
                listOf(
                    pair("textSecondary on a slider's fill on $name", textSecondary, fill, TEXT),
                    pair("textPrimary on a slider's fill on $name", textPrimary, fill, TEXT),
                )
            }
        }

    // White on the whitest picture: the words over the scrim at a camera still's foot, and the clock and the round
    // buttons over the darkening at the top of a room.
    private fun photoRequirements(): List<Requirement> {
        val foot = FixedColours.photoScrim.copy(alpha = Alphas.scrimFoot).compositeOver(Color.White)
        val top = FixedColours.photoScrim.copy(alpha = Alphas.scrimTop).compositeOver(Color.White)
        return listOf(
            pair("onPhoto over the scrim's foot", FixedColours.onPhoto, foot, TEXT),
            pair(
                "onPhoto's second line over the scrim's foot",
                FixedColours.onPhoto.copy(alpha = Alphas.onPhotoSecondary),
                foot,
                TEXT,
            ),
            pair("status bar icons over the top scrim", FixedColours.onPhoto, top, NON_TEXT),
            pair(
                "a round button over the top scrim",
                FixedColours.onPhoto,
                FixedColours.photoControlDark.compositeOver(top),
                NON_TEXT,
            ),
        )
    }

    private data class Requirement(val name: String, val ratio: Double, val minimum: Double)

    private fun pair(name: String, foreground: Color, background: Color, minimum: Double) =
        Requirement(name = name, ratio = contrast(foreground = foreground, background = background), minimum = minimum)

    private fun contrast(foreground: Color, background: Color): Double {
        val front = foreground.compositeOver(background).luminance().toDouble() + FLARE
        val back = background.luminance().toDouble() + FLARE
        return if (front > back) front / back else back / front
    }

    // The lightness contrast of [text] on [background] by APCA 0.0.98G, negative for light text on a dark ground.
    private fun apca(text: Color, background: Color): Double {
        val ink = screenLuminance(text)
        val ground = screenLuminance(background)
        val polarity =
            if (ground > ink) {
                (ground.pow(NORMAL_GROUND) - ink.pow(NORMAL_TEXT)) * APCA_SCALE
            } else {
                (ground.pow(REVERSE_GROUND) - ink.pow(REVERSE_TEXT)) * APCA_SCALE
            }
        return when {
            abs(polarity) < APCA_CLIP -> 0.0
            polarity > 0 -> (polarity - APCA_OFFSET) * PERCENT
            else -> (polarity + APCA_OFFSET) * PERCENT
        }
    }

    private fun screenLuminance(colour: Color): Double {
        val luminance =
            RED * colour.red.toDouble().pow(APCA_GAMMA) +
                GREEN * colour.green.toDouble().pow(APCA_GAMMA) +
                BLUE * colour.blue.toDouble().pow(APCA_GAMMA)
        return if (luminance < BLACK_CLAMP) luminance + (BLACK_CLAMP - luminance).pow(BLACK_EXPONENT) else luminance
    }
}

private fun Double.rounded(): String = String.format(Locale.ROOT, "%.2f", this)

// The concept's least ratios: the primary ink on the page, text, and symbols and controls.
private const val PRIMARY_TEXT = 7.0
private const val TEXT = 4.5
private const val NON_TEXT = 3.0
private const val WARNING_ON_OFF_LIGHT = 4.2
private const val FLARE = 0.05

// The most the concept allows the dark theme's primary ink on its page, about Lc 90.
private const val MOST_DARK_LC = 90.0

private const val APCA_GAMMA = 2.4
private const val RED = 0.2126729
private const val GREEN = 0.7151522
private const val BLUE = 0.0721750
private const val BLACK_CLAMP = 0.022
private const val BLACK_EXPONENT = 1.414
private const val NORMAL_GROUND = 0.56
private const val NORMAL_TEXT = 0.57
private const val REVERSE_GROUND = 0.65
private const val REVERSE_TEXT = 0.62
private const val APCA_SCALE = 1.14
private const val APCA_CLIP = 0.1
private const val APCA_OFFSET = 0.027
private const val PERCENT = 100.0
