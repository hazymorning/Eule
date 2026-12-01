package io.github.hazymorning.zuhause.design.palette

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.hazymorning.zuhause.design.FixedColours
import io.github.hazymorning.zuhause.design.Scrims
import io.github.hazymorning.zuhause.design.TextScrim
import org.junit.Assert.assertTrue
import org.junit.Test

/** The contrast guarantee (foundations 9.7): every requirement of foundations 9.1 to 9.4 holds. */
class ContrastTest {
    @Test
    fun `every role requirement holds for every seed accent and theme`() {
        val failures =
            Theme.entries.flatMap { theme ->
                Accent.entries.flatMap { accent ->
                    sweepSeeds.flatMap { seed ->
                        val palette = paletteOf(seed = seed, theme = theme, accent = accent)
                        requirements(palette = palette, theme = theme, accent = accent)
                            .filterNot { it.holds }
                            .map { "$theme $accent $seed: $it" }
                    }
                }
            }
        assertTrue(failures.take(REPORTED).joinToString(separator = "\n"), failures.isEmpty())
    }

    @Test
    fun `generated washes hold between their stops`() {
        val failures =
            Theme.entries.flatMap { theme ->
                generatedSeeds.flatMap { seed ->
                    val palette = paletteOf(seed = seed, theme = theme, accent = Accent.Lamp)
                    val wash = samples(start = palette.backdropTop, stop = palette.backdropBottom)
                    val face = samples(start = palette.roomFaceStart, stop = palette.roomFaceEnd)
                    val inks =
                        listOf(
                            "onSurface" to palette.onSurface,
                            "onSurfaceMuted" to palette.onSurfaceMuted,
                            "warning" to palette.warning,
                        )
                    val onWash =
                        wash.flatMap { sample ->
                            inks.map { (name, ink) -> pair(name, ink to sample, TEXT) } +
                                pair("outline", palette.outline to sample, NON_TEXT)
                        }
                    val onFace =
                        face.flatMap { sample ->
                            listOf(
                                pair("onSurface on the room face", palette.onSurface to sample, TEXT),
                                pair("warning on the room face", palette.warning to sample, TEXT),
                            )
                        }
                    (onWash + onFace).filterNot { it.holds }.map { "$theme $seed: $it" }
                }
            }
        assertTrue(failures.take(REPORTED).joinToString(separator = "\n"), failures.isEmpty())
    }

    @Test
    fun `image backdrops hold at their worst pixel`() {
        val failures =
            worstImages.flatMap { (name, pixels) ->
                BackdropPlace.entries.flatMap { place ->
                    val prepared =
                        prepareBackdropImage(
                            pixels = pixels,
                            width = image.width,
                            height = image.height,
                            window = window,
                            place = place,
                        )
                    Theme.entries.flatMap { theme ->
                        val drawing = drawing(prepared = prepared, pixels = pixels, place = place, theme = theme)
                        worstPixel(name = name, drawing = drawing)
                    }
                }
            }
        assertTrue(failures.joinToString(separator = "\n"), failures.isEmpty())
    }

    @Test
    fun `fixed image scrims hold against pure white`() {
        val flat = { scrim: TextScrim -> over(layer = scrim.colour.copy(alpha = scrim.alpha), background = WHITE) }
        val underCard = flat(Scrims.roomCardImage)
        val underWarning = flat(Scrims.roomCardImageWarning)
        val underCamera = flat(Scrims.cameraStill)
        val underStatusBar = over(layer = Scrims.systemBar.colour, background = WHITE)
        val muted = { under: Int ->
            contrast(first = over(layer = FixedColours.onImageMuted, background = under), second = under)
        }
        val white = { under: Int -> contrast(first = WHITE, second = under) }
        val requirements =
            listOf(
                ratio(name = "onImage on the card", ratio = white(underCard), minimum = Contrast.text),
                ratio(name = "onImageMuted on the card", ratio = muted(underCard), minimum = Contrast.text),
                ratio(name = "onImage on the camera still", ratio = white(underCamera), minimum = Contrast.text),
                ratio(name = "onImageMuted on the camera still", ratio = muted(underCamera), minimum = Contrast.text),
                ratio(
                    name = "warningOnImage on the warning card",
                    ratio = contrast(first = WARNING_ON_IMAGE, second = underWarning),
                    minimum = Contrast.text,
                ),
                ratio(name = "status-bar icons", ratio = white(underStatusBar), minimum = Contrast.nonText),
            )
        assertTrue(requirements.filterNot { it.holds }.joinToString(separator = "\n"), requirements.all { it.holds })
    }

    @Test
    fun `palette mix holds midway`() {
        val failures =
            Theme.entries.flatMap { theme ->
                val palettes = generatedSeeds.map { paletteOf(seed = it, theme = theme, accent = Accent.Lamp) }
                palettes.flatMap { start ->
                    palettes.flatMap { stop ->
                        listOf(QUARTER, HALF, QUARTER + HALF).flatMap { fraction ->
                            mixRequirements(lerp(start = start, stop = stop, fraction = fraction))
                                .filterNot { it.holds }
                                .map { "$theme $fraction: $it" }
                        }
                    }
                }
            }
        assertTrue(failures.take(REPORTED).joinToString(separator = "\n"), failures.isEmpty())
    }

    @Test
    fun `the name veil never exceeds its bound`() {
        val zones = listOf(WHITE, BLACK).map { ChannelBounds(darkest = it, brightest = it) }
        val needed =
            Theme.entries.flatMap { theme ->
                generatedSeeds.flatMap { seed ->
                    val palette = paletteOf(seed = seed, theme = theme, accent = Accent.Lamp)
                    zones.map { zone ->
                        minOf(
                            a = veilAlpha(zone = zone, text = FixedColours.onImage, veil = Scrims.nameVeilDark),
                            b = veilAlpha(zone = zone, text = palette.onSurface, veil = palette.backdropTop),
                        )
                    }
                }
            }
        assertTrue("needed ${needed.max()}", needed.all { it <= Scrims.nameVeilMax })
    }
}

// The two stops of a gradient and the samples between them, interpolated in encoded sRGB as drawn.
private fun samples(start: Color, stop: Color): List<Color> =
    (0..WASH_SAMPLES).map { sample ->
        encodedMix(start = start, stop = stop, fraction = sample / WASH_SAMPLES.toFloat())
    }

private fun drawing(prepared: PreparedImage, pixels: IntArray, place: BackdropPlace, theme: Theme): ImageDrawing {
    val imageRange = prepared.fit.getValue(theme).imageRange
    val palette = paletteOf(seed = prepared.seed, theme = theme, accent = Accent.Lamp, imageRange = imageRange)
    return ImageDrawing(
        prepared = prepared,
        sharp = pixels,
        size = image,
        palette = palette,
        place = place,
        theme = theme,
    )
}

// The failures at the worst drawn pixel: both inks under the soft layer's wash and in the room top,
// and the warning text and the outline under the wash.
private fun worstPixel(name: String, drawing: ImageDrawing): List<String> {
    val room = drawing.place == BackdropPlace.Room
    val zone = if (room) drawing.roomTopZone(pixelsPerDp = PIXELS_PER_DP) else emptyList()
    val soft = drawing.softUnderWash()
    val p = drawing.palette
    val checks =
        listOf(
            Triple("onSurface", p.onSurface, soft + zone) to Contrast.text,
            Triple("onSurfaceMuted", p.onSurfaceMuted, soft + zone) to Contrast.text,
            Triple("warning", p.warning, soft) to Contrast.text,
            Triple("outline", p.outline, soft) to Contrast.nonText,
        )
    return checks.mapNotNull { (check, minimum) ->
        val (role, ink, drawn) = check
        val lowest = drawn.minOf { contrast(first = ink.toArgb(), second = it) }
        "$name ${drawing.place} ${drawing.theme} $role: $lowest".takeIf { lowest < minimum }
    }
}

private fun mixRequirements(mixed: Palette): List<Requirement> {
    val m = mixed
    val backgrounds =
        listOf(m.backdropTop, m.backdropBottom) +
            listOf(m.surface, m.surfacePressed, m.surfaceSheet, m.surfaceField, m.surfaceDisabled)
    return backgrounds.flatMap { background ->
        listOf(
            pair("onSurface", m.onSurface to background, TEXT),
            pair("onSurfaceMuted", m.onSurfaceMuted to background, TEXT),
        )
    }
}

private val sweepSeeds: List<Seed> =
    (0 until FULL_TURN step HUE_STEP).flatMap { hue ->
        listOf(0f, 0.01f, 0.02f, 0.032f, 0.04f, 0.05f).map { chroma ->
            Seed(hue = hue.toFloat(), chroma = minOf(a = chroma, b = Seeds.chromaCap(hue.toFloat())))
        }
    }

private val generatedSeeds: List<Seed> =
    Seeds.generatedHues.map { Seed(hue = it, chroma = minOf(a = Seeds.generatedChroma, b = Seeds.chromaCap(it))) } +
        Seed.Home

private const val FULL_TURN = 360
private const val HUE_STEP = 5
private const val WASH_SAMPLES = 32
private const val REPORTED = 20
private const val QUARTER = 0.25f
private const val HALF = 0.5f

private const val BLACK = 0xFF000000.toInt()

private const val PIXELS_PER_DP = 2f
private val window = DpSize(width = 412.dp, height = 915.dp)
private val image =
    IntSize(
        width = (window.width.value * PIXELS_PER_DP).toInt(),
        height = (window.height.value * PIXELS_PER_DP).toInt(),
    )

// Synthetic worst cases for the prepare step (foundations 9.7, test 3).
private val worstImages: List<Pair<String, IntArray>> =
    listOf(
        "white" to drawn { _, _ -> WHITE },
        "black" to drawn { _, _ -> BLACK },
        "checker" to drawn { x, y -> if ((x / CHECKER + y / CHECKER) % 2 == 0) WHITE else BLACK },
        "highlights on black" to drawn { x, y -> if (isHighlight(x = x, y = y)) WHITE else BLACK },
        "white line on grey" to drawn { _, y -> if (y == LINE_ROW) WHITE else GREY },
        "saturated 300" to drawn { _, _ -> oklch(lightness = 0.6f, chroma = 0.3f, hue = 300f) },
    )

private fun drawn(pixel: (Int, Int) -> Int) =
    IntArray(size = image.width * image.height) { pixel(it % image.width, it / image.width) }

private const val CHECKER = 6
private const val HIGHLIGHT_PITCH = 40
private const val HIGHLIGHT_SIZE = 2

private fun isHighlight(x: Int, y: Int) = x % HIGHLIGHT_PITCH < HIGHLIGHT_SIZE && y % HIGHLIGHT_PITCH < HIGHLIGHT_SIZE

private const val GREY = 0xFF808080.toInt()

// Inside the room-top text zone, where the sharp image shows.
private const val LINE_ROW = 600
