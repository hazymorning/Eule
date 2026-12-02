package io.github.hazymorning.zuhause.design.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

/**
 * The contrast guarantee: every text and background pair the kit draws meets WCAG AA (4.5:1 for
 * text, 3:1 for icons) in both themes with every accent, white text on a white picture included.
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
            val softOnSurface = accentSoft.compositeOver(surface)
            val offlineFace = surfaceMuted.copy(alpha = Alphas.offline).compositeOver(canvas)
            val faces =
                mapOf(
                    "canvas" to canvas,
                    "surface" to surface,
                    "surfaceMuted" to surfaceMuted,
                    "warningSurface" to warningSurface,
                    "header" to bar.compositeOver(canvas),
                    "weatherStart" to weatherStart,
                    "weatherEnd" to weatherEnd,
                    "offline card" to offlineFace,
                ) +
                    RoomTone.entries.flatMap { listOf("$it start" to toneStart(it), "$it" to tone(it)) }
            faces.flatMap { (name, face) ->
                listOf(
                    text(name = "ink on $name", foreground = ink, background = face),
                    text(name = "inkMuted on $name", foreground = inkMuted, background = face),
                )
            } +
                listOf(
                    text(name = "accent on surface", foreground = accent, background = surface),
                    text(name = "accent on canvas", foreground = accent, background = canvas),
                    text(name = "soft chip on surface", foreground = accent, background = softOnSurface),
                    text(
                        name = "soft chip on canvas",
                        foreground = accent,
                        background = accentSoft.compositeOver(canvas),
                    ),
                    text(name = "onAccent on accent", foreground = onAccent, background = accent),
                    text(name = "warning on warningSurface", foreground = warning, background = warningSurface),
                    text(name = "warning on surface", foreground = warning, background = surface),
                    text(name = "onWarning on warning", foreground = onWarning, background = warning),
                    icon(name = "accent icon on surface", foreground = accent, background = surface),
                    icon(
                        name = "muted action on its well",
                        foreground = inkMuted,
                        background = iconWell.compositeOver(surfaceMuted),
                    ),
                ) +
                photoRequirements()
        }

    // White text on the whitest picture, under the scrim where text may begin and on the labels
    // and buttons that sit on a picture.
    private fun photoRequirements(): List<Requirement> =
        listOf(
            text(
                name = "onPhoto under the scrim on a white picture",
                foreground = FixedColours.onPhoto,
                background = FixedColours.photoScrim.copy(alpha = Alphas.scrimText).compositeOver(Color.White),
            ),
            text(
                name = "onPhoto on a label on a white picture",
                foreground = FixedColours.onPhoto,
                background = FixedColours.photoControl.compositeOver(Color.White),
            ),
        )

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
