package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cbrt
import kotlin.math.hypot
import kotlin.math.pow

/**
 * The calm guarantee, measured in OKLCH, where chroma is how colourful a colour looks. In the dark theme every accent
 * is a muted pigment: its chroma stays at most [MOST_CHROMA], and a green's at most [MOST_GREEN_CHROMA], since a green
 * glows sooner than any other hue on a dark canvas. So no accent can turn loud again, as a bright green on black once
 * did. A room's tone is a grey with a faint tint, at most [MOST_TONE_CHROMA], and never a green one, which reads as a
 * cast on a grey face. The weather card's faces may tint a little more, at most [MOST_WEATHER_CHROMA], and never green;
 * its plain face, while the weather is out of reach, is the passive face every card wears, no tint of its own.
 */
class CalmColoursTest {
    @Test
    fun `no accent glows in the dark theme`() {
        val loud =
            Accent.entries.mapNotNull { accent ->
                val (chroma, hue) = oklch(accent.swatch(isDark = true))
                val most = if (hue in GREENS) MOST_GREEN_CHROMA else MOST_CHROMA
                "$accent: chroma ${chroma.rounded()} at hue ${hue.rounded()}, at most $most".takeIf { chroma > most }
            }
        assertTrue(loud.joinToString(separator = "\n"), loud.isEmpty())
    }

    @Test
    fun `no room tone casts green`() {
        val tinted =
            RoomTone.entries.flatMap { tone -> listOf("$tone light" to tone.light, "$tone dark" to tone.dark) }
                .mapNotNull { (name, colour) ->
                    val (chroma, hue) = oklch(colour)
                    val most = if (hue in GREENS) MOST_GREEN_TONE_CHROMA else MOST_TONE_CHROMA
                    "$name: chroma ${chroma.rounded()} at hue ${hue.rounded()}, at most $most".takeIf { chroma > most }
                }
        assertTrue(tinted.joinToString(separator = "\n"), tinted.isEmpty())
    }

    @Test
    fun `no weather face is loud or green`() {
        val loud =
            WeatherTone.entries
                .filter { it != WeatherTone.Plain }
                .flatMap { tone -> listOf("$tone light" to tone.light, "$tone dark" to tone.dark) }
                .mapNotNull { (name, colour) ->
                    val (chroma, hue) = oklch(colour)
                    val most = if (hue in GREENS) MOST_GREEN_TONE_CHROMA else MOST_WEATHER_CHROMA
                    "$name: chroma ${chroma.rounded()} at hue ${hue.rounded()}, at most $most".takeIf { chroma > most }
                }
        assertTrue(loud.joinToString(separator = "\n"), loud.isEmpty())
    }

    // The chroma and the hue in degrees of an sRGB colour, by Björn Ottosson's OKLab.
    private fun oklch(colour: Color): Pair<Double, Double> {
        val (r, g, b) = listOf(colour.red, colour.green, colour.blue).map { linear(it.toDouble()) }
        val l = cbrt(0.4122214708 * r + 0.5363325363 * g + 0.0514459929 * b)
        val m = cbrt(0.2119034982 * r + 0.6806995451 * g + 0.1073969566 * b)
        val s = cbrt(0.0883024619 * r + 0.2817188376 * g + 0.6299787005 * b)
        val a = 1.9779984951 * l - 2.4285922050 * m + 0.4505937099 * s
        val bb = 0.0259040371 * l + 0.7827717662 * m - 0.8086757660 * s
        val hue = (Math.toDegrees(atan2(bb, a)) + FULL_TURN) % FULL_TURN
        return hypot(a, bb) to hue
    }

    private fun linear(channel: Double): Double =
        if (channel <= SRGB_KNEE) {
            channel / SRGB_SLOPE
        } else {
            ((channel + SRGB_OFFSET) / (1 + SRGB_OFFSET)).pow(SRGB_GAMMA)
        }
}

private fun Double.rounded(): String = String.format(Locale.ROOT, "%.3f", this)

private const val MOST_CHROMA = 0.065
private const val MOST_GREEN_CHROMA = 0.045
private const val MOST_TONE_CHROMA = 0.015

// Enough to tell the sun from rain at a glance, far short of a colour.
private const val MOST_WEATHER_CHROMA = 0.026

// As little as the canvas's own: a grey whose hue no one can tell.
private const val MOST_GREEN_TONE_CHROMA = 0.004

// The hues in OKLCH that read as green, from yellow-green to the blue-greens.
private val GREENS = 100.0..200.0

private const val FULL_TURN = 360.0
private const val SRGB_KNEE = 0.04045
private const val SRGB_SLOPE = 12.92
private const val SRGB_OFFSET = 0.055
private const val SRGB_GAMMA = 2.4
