package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow

/**
 * The calm guarantee of the owner's colour concept, measured in OKLCH, where chroma is how colourful a colour looks.
 * Every face and ink is a grey of one faint cool tint, and the dark theme's text is never pure white. An own accent
 * keeps its hue in both themes and is calm in the dark one, where bright colours flicker, and in the light theme it is
 * the colour picked wherever that stands out; the neutral accent is the primary ink. The weather card's faces are one
 * lightness in every weather, faintly tinted, and never warm.
 */
class CalmColoursTest {
    @Test
    fun `one grey scale serves every face and ink`() {
        val tinted =
            listOf(false, true).flatMap { isDark ->
                val colours = Colours.forTheme(isDark = isDark, accent = Accent.Default)
                greys(colours).mapNotNull { (name, colour) ->
                    val chroma = oklch(colour).chroma
                    "${if (isDark) "dark" else "light"} $name: chroma ${chroma.rounded()}"
                        .takeIf { chroma > MOST_GREY_CHROMA }
                }
            }
        assertTrue(tinted.joinToString(separator = "\n"), tinted.isEmpty())
        assertNotEquals(Color.White, Colours.forTheme(isDark = true, accent = Accent.Default).textPrimary)
    }

    @Test
    fun `an own accent keeps its hue and is calmer in the dark theme`() {
        val loud =
            sampleAccents.filterIsInstance<Accent.Own>().mapNotNull { accent ->
                val light = oklch(Colours.forTheme(isDark = false, accent = accent).accent)
                val dark = oklch(Colours.forTheme(isDark = true, accent = accent).accent)
                val turn = hueTurn(light.hue, dark.hue)
                when {
                    // A hue barely shows in a grey, and a hex code's steps turn it there.
                    dark.chroma >= HUED && turn > MOST_HUE_TURN ->
                        "${accent.key}: hue ${light.hue.rounded()}, in dark ${dark.hue.rounded()}"
                    dark.chroma > light.chroma + CHROMA_STEP ->
                        "${accent.key}: chroma ${dark.chroma.rounded()} in dark over light's ${light.chroma.rounded()}"
                    dark.chroma > MOST_DARK_CHROMA -> "${accent.key}: chroma ${dark.chroma.rounded()} in dark"
                    else -> null
                }
            }
        assertTrue(loud.joinToString(separator = "\n"), loud.isEmpty())
        listOf(false, true).forEach { isDark ->
            val colours = Colours.forTheme(isDark = isDark, accent = Accent.Neutral)
            assertEquals(colours.textPrimary, colours.accent)
        }
    }

    @Test
    fun `an own colour that stands out is the light theme's accent as it is, else it is darkened, its hue kept`() {
        val emerald = checkNotNull(colourOfHex("#017C59"))
        assertEquals(emerald, Colours.forTheme(isDark = false, accent = Accent.Own(emerald)).accent)
        val yellow = checkNotNull(colourOfHex("#FFFF00"))
        val shaded = oklch(Colours.forTheme(isDark = false, accent = Accent.Own(yellow)).accent)
        assertTrue("lightness ${shaded.lightness.rounded()}", shaded.lightness < oklch(yellow).lightness)
        assertTrue("hue ${shaded.hue.rounded()}", hueTurn(shaded.hue, oklch(yellow).hue) <= MOST_HUE_TURN)
    }

    @Test
    fun `the weather discs are one lightness, faintly tinted and cool`() {
        val off =
            WeatherTone.entries
                .filter { it != WeatherTone.Plain }
                .flatMap { tone ->
                    listOf(
                        Triple("$tone light", tone.light, LIGHT_WEATHER),
                        Triple("$tone dark", tone.dark, DARK_WEATHER),
                    )
                }
                .mapNotNull { (name, colour, lightness) ->
                    val (l, chroma, hue) = oklch(colour)
                    when {
                        abs(l - lightness) > LIGHTNESS_SPREAD -> "$name: lightness ${l.rounded()}, not $lightness"
                        chroma > MOST_WEATHER_CHROMA -> "$name: chroma ${chroma.rounded()}"
                        chroma >= TINTED && hue !in COOL -> "$name: hue ${hue.rounded()}, not a sky's"
                        else -> null
                    }
                }
        assertTrue(off.joinToString(separator = "\n"), off.isEmpty())
    }

    private fun greys(colours: Colours): List<Pair<String, Color>> =
        with(colours) {
            listOf(
                "bg" to bg,
                "surfaceOff" to surfaceOff,
                "surfaceOn" to surfaceOn,
                "surfaceCard" to surfaceCard,
                "nav" to nav,
                "control" to control,
                "controlOnSurface" to controlOnSurface,
                "track" to track,
                "textPrimary" to textPrimary,
                "textSecondary" to textSecondary,
                "textTertiary" to textTertiary,
                "onAccent" to onAccent,
            )
        }

    private data class Oklch(val lightness: Double, val chroma: Double, val hue: Double)

    // The lightness, chroma and hue in degrees of an sRGB colour, by Björn Ottosson's OKLab.
    private fun oklch(colour: Color): Oklch {
        val (r, g, b) = listOf(colour.red, colour.green, colour.blue).map { linear(it.toDouble()) }
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val lightness = 0.2104542553 * l + 0.7936177850 * m - 0.0040720468 * s
        val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        val hue = (Math.toDegrees(atan2(bb, a)) + FULL_TURN) % FULL_TURN
        return Oklch(lightness = lightness, chroma = hypot(a, bb), hue = hue)
    }

    private fun linear(channel: Double): Double =
        if (channel <= SRGB_KNEE) {
            channel / SRGB_SLOPE
        } else {
            ((channel + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)
        }
}

private fun Double.rounded(): String = String.format(Locale.ROOT, "%.4f", this)

// The concept's 0.008, give or take what a value in hex rounds to.
private const val MOST_GREY_CHROMA = 0.009

// How far an accent's hue may turn between its two shades: what a value in hex rounds to. Under this chroma a colour
// is near enough a grey that its hue does not count, and a hex code's steps may change chroma by this much.
private const val MOST_HUE_TURN = 2.0
private const val HUED = 0.03
private const val CHROMA_STEP = 0.002

// The most colour an accent has in the dark theme, as the concept's accents have there.
private const val MOST_DARK_CHROMA = 0.101

// The weather card's lightness in each theme, a face's that is on, raised off the block it lies in, its chroma at
// most, and the hues of a sky.
private const val LIGHT_WEATHER = 0.975
private const val DARK_WEATHER = 0.305
private const val LIGHTNESS_SPREAD = 0.005
private const val MOST_WEATHER_CHROMA = 0.024
private const val TINTED = 0.01
private val COOL = 200.0..290.0

private const val FULL_TURN = 360.0
private const val SRGB_KNEE = 0.04045
private const val SRGB_SLOPE = 12.92
private const val SRGB_OFFSET = 0.055
private const val SRGB_GAMMA = 2.4
