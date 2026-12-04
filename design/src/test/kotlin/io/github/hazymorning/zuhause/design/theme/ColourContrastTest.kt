package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * The contrast guarantee: every text and background pair the kit draws meets WCAG AA (4.5:1 for text, 3:1 for icons)
 * in both themes with every accent, white on the whitest room picture included. A dimmed card of a device that is
 * offline is exempt, as WCAG exempts inactive controls.
 */
class ColourContrastTest {
    @Test
    fun `every pair meets WCAG AA in both themes with every accent`() {
        val failures =
            listOf(false, true).flatMap { isDark ->
                Accent.entries.flatMap { accent ->
                    requirements(Colours.forTheme(isDark = isDark, accent = accent))
                        .filter { it.ratio < it.minimum }
                        .map { failure ->
                            "${if (isDark) "dark" else "light"} $accent ${failure.name}: ${failure.ratio.rounded()}"
                        }
                }
            }
        assertTrue(failures.joinToString(separator = "\n"), failures.isEmpty())
    }

    private fun requirements(colours: Colours): List<Requirement> =
        with(colours) {
            // The steps all three inks stand on.
            val surfaces =
                mapOf(
                    "canvas" to canvas,
                    "surfacePassive" to surfacePassive,
                    "surfaceActive" to surfaceActive,
                    "surfaceElevated" to surfaceElevated,
                    "navigation" to navigation,
                )
            // The faces of rooms without a picture and of the weather card, and the discs and pills that carry a
            // word, such as Off or a segment's label: ink and the second ink only.
            val others =
                RoomTone.entries.associate { "$it" to tone(it) } +
                    WeatherTone.entries.associate { "weather $it" to tone(it) } +
                    mapOf("control" to control, "controlRaised" to controlRaised)
            val inks =
                (surfaces + others).flatMap { (name, face) ->
                    listOf(
                        text(name = "ink on $name", foreground = ink, background = face),
                        text(name = "inkSecondary on $name", foreground = inkSecondary, background = face),
                    )
                } +
                    surfaces.map { (name, face) ->
                        text(name = "inkTertiary on $name", foreground = inkTertiary, background = face)
                    }
            // A quiet control's fill over each step it can lie on: a key, a round button, a tile's label.
            val fills =
                listOf(canvas, surfaceActive, surfaceElevated).flatMap { face ->
                    val name = surfaces.entries.first { it.value == face }.key
                    listOf(
                        text(name = "ink on fill on $name", foreground = ink, background = fill.compositeOver(face)),
                        text(
                            name = "inkSecondary on fill on $name",
                            foreground = inkSecondary,
                            background = fill.compositeOver(face),
                        ),
                        text(
                            name = "ink on sunk on $name",
                            foreground = ink,
                            background = sunk.compositeOver(fill.compositeOver(face)),
                        ),
                    )
                }
            val accents =
                listOf(canvas, surfaceActive, surfaceElevated).flatMap { face ->
                    val name = surfaces.entries.first { it.value == face }.key
                    listOf(
                        text(name = "accent on $name", foreground = accent, background = face),
                        text(name = "accent on accentSoft on $name", foreground = accent, background = accentSoft.compositeOver(face)),
                        text(name = "ink on accentSoft on $name", foreground = ink, background = accentSoft.compositeOver(face)),
                    )
                }
            inks + fills + accents +
                listOf(
                    text(name = "onAccent on accent", foreground = onAccent, background = accent),
                    text(name = "warning on warningSurface", foreground = warning, background = warningSurface),
                    text(name = "ink on warningSurface", foreground = ink, background = warningSurface),
                    text(name = "warning on surfaceActive", foreground = warning, background = surfaceActive),
                    text(name = "warning on canvas", foreground = warning, background = canvas),
                    text(name = "onWarning on warning", foreground = onWarning, background = warning),
                    icon(name = "accent icon on surfacePassive", foreground = accent, background = surfacePassive),
                    icon(name = "ink icon on control", foreground = ink, background = control),
                    icon(name = "inkTertiary icon on artwork", foreground = inkTertiary, background = artwork),
                ) +
                WeatherTone.entries.flatMap { tone ->
                    listOf(
                        text(name = "ink on weather $tone", foreground = ink, background = tone(tone)),
                        text(name = "inkSecondary on weather $tone", foreground = inkSecondary, background = tone(tone)),
                    )
                } +
                photoRequirements()
        }

    // White on the whitest picture: a room's name over the scrim at its foot, its second line, and the clock and the
    // round buttons over the darkening at the top of a room.
    private fun photoRequirements(): List<Requirement> {
        val foot = FixedColours.photoScrim.copy(alpha = Alphas.scrimFoot).compositeOver(Color.White)
        val top = FixedColours.photoScrim.copy(alpha = Alphas.scrimTop).compositeOver(Color.White)
        return listOf(
            text(name = "onPhoto over the scrim's foot", foreground = FixedColours.onPhoto, background = foot),
            text(
                name = "onPhoto's second line over the scrim's foot",
                foreground = FixedColours.onPhoto.copy(alpha = Alphas.onPhotoSecondary),
                background = foot,
            ),
            icon(name = "status bar icons over the top scrim", foreground = FixedColours.onPhoto, background = top),
            icon(
                name = "a round button on a picture",
                foreground = FixedColours.onPhoto,
                background = FixedColours.photoControl.compositeOver(Color.White),
            ),
        )
    }

    private data class Requirement(val name: String, val ratio: Double, val minimum: Double)

    private fun text(name: String, foreground: Color, background: Color) =
        Requirement(name = name, ratio = contrast(foreground = foreground, background = background), minimum = TEXT)

    private fun icon(name: String, foreground: Color, background: Color) =
        Requirement(name = name, ratio = contrast(foreground = foreground, background = background), minimum = NON_TEXT)

    private fun contrast(foreground: Color, background: Color): Double {
        val front = foreground.compositeOver(background).luminance().toDouble() + FLARE
        val back = background.luminance().toDouble() + FLARE
        return if (front > back) front / back else back / front
    }
}

private fun Double.rounded(): String = String.format(Locale.ROOT, "%.2f", this)

private const val TEXT = 4.5
private const val NON_TEXT = 3.0
private const val FLARE = 0.05
