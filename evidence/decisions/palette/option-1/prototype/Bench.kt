package bench

import contrast.Contrast
import hct.Hct
import palettes.TonalPalette
import quantize.QuantizerCelebi
import score.Score
import java.awt.RenderingHints
import java.awt.image.BufferedImage
import java.io.File
import javax.imageio.ImageIO
import kotlin.math.ceil
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sqrt

// Times the work option 1 does once per backdrop, on the JVM. It is the same code path the app
// would run off the main thread: analysis, quantise, score, palettes, soft bitmap, contrast solve.

const val W = 1080
const val H = 2400
const val SOFT_W = W / 8
const val SOFT_H = H / 8

val LINEAR = DoubleArray(256) { i ->
    val c = i / 255.0
    if (c <= 0.04045) c / 12.92 else ((c + 0.055) / 1.055).pow(2.4)
}

fun lum(r: Int, g: Int, b: Int) = 0.2126 * LINEAR[r] + 0.7152 * LINEAR[g] + 0.0722 * LINEAR[b]

fun load(file: File): IntArray {
    val src = ImageIO.read(file)
    val target = W.toDouble() / H
    val (cw, ch) = if (src.width.toDouble() / src.height > target) {
        (src.height * target).toInt() to src.height
    } else {
        src.width to (src.width / target).toInt()
    }
    val crop = src.getSubimage((src.width - cw) / 2, (src.height - ch) / 2, cw, ch)
    val out = BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB)
    val g = out.createGraphics()
    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
    g.drawImage(crop, 0, 0, W, H, null)
    g.dispose()
    return out.getRGB(0, 0, W, H, null, 0, W)
}

/** Box average: what a decoder's target-size sampling approximates. */
fun downscale(px: IntArray, w: Int, h: Int, ow: Int, oh: Int): IntArray {
    val out = IntArray(ow * oh)
    for (y in 0 until oh) {
        val y0 = y * h / oh
        val y1 = maxOf(y0 + 1, (y + 1) * h / oh)
        for (x in 0 until ow) {
            val x0 = x * w / ow
            val x1 = maxOf(x0 + 1, (x + 1) * w / ow)
            var r = 0; var gg = 0; var b = 0; var n = 0
            for (yy in y0 until y1) for (xx in x0 until x1) {
                val p = px[yy * w + xx]
                r += (p shr 16) and 255; gg += (p shr 8) and 255; b += p and 255; n++
            }
            out[y * ow + x] = (0xFF shl 24) or ((r / n) shl 16) or ((gg / n) shl 8) or (b / n)
        }
    }
    return out
}

fun blur(ch: FloatArray, w: Int, h: Int, sigma: Double): FloatArray {
    val radius = ceil(sigma * 3).toInt()
    val k = FloatArray(2 * radius + 1) { i -> exp(-((i - radius) * (i - radius)) / (2 * sigma * sigma)).toFloat() }
    val sum = k.sum()
    for (i in k.indices) k[i] /= sum
    val tmp = FloatArray(w * h)
    val out = FloatArray(w * h)
    for (y in 0 until h) for (x in 0 until w) {
        var acc = 0f
        for (i in k.indices) acc += k[i] * ch[y * w + (x + i - radius).coerceIn(0, w - 1)]
        tmp[y * w + x] = acc
    }
    for (y in 0 until h) for (x in 0 until w) {
        var acc = 0f
        for (i in k.indices) acc += k[i] * tmp[(y + i - radius).coerceIn(0, h - 1) * w + x]
        out[y * w + x] = acc
    }
    return out
}

class Soft(val pixels: IntArray, val alpha: Double)

fun worstRatio(r: FloatArray, g: FloatArray, b: FloatArray, n: Int, a: Double, scrim: Int, textLum: Double): Double {
    val sr = ((scrim shr 16) and 255).toFloat(); val sg = ((scrim shr 8) and 255).toFloat(); val sb = (scrim and 255).toFloat()
    var minY = 2.0
    var maxY = -1.0
    val fa = a.toFloat()
    for (i in 0 until n) {
        val y = lum(
            ((1 - fa) * r[i] + fa * sr).roundToInt().coerceIn(0, 255),
            ((1 - fa) * g[i] + fa * sg).roundToInt().coerceIn(0, 255),
            ((1 - fa) * b[i] + fa * sb).roundToInt().coerceIn(0, 255),
        )
        if (y < minY) minY = y
        if (y > maxY) maxY = y
    }
    return when {
        textLum <= minY -> (minY + 0.05) / (textLum + 0.05)
        textLum >= maxY -> (textLum + 0.05) / (maxY + 0.05)
        else -> 1.0
    }
}

fun solveAlpha(r: FloatArray, g: FloatArray, b: FloatArray, n: Int, scrim: Int, text: Int, minAlpha: Double, need: Double): Double {
    val tl = lum((text shr 16) and 255, (text shr 8) and 255, text and 255)
    if (worstRatio(r, g, b, n, minAlpha, scrim, tl) >= need) return minAlpha
    var lo = minAlpha
    var hi = 1.0
    repeat(12) {
        val mid = (lo + hi) / 2
        if (worstRatio(r, g, b, n, mid, scrim, tl) >= need) hi = mid else lo = mid
    }
    return hi
}

fun soft(full: IntArray, scrim: Int, text: Int, minAlpha: Double): Soft {
    val small = downscale(full, W, H, SOFT_W, SOFT_H)
    val n = small.size
    val r = blur(FloatArray(n) { ((small[it] shr 16) and 255).toFloat() }, SOFT_W, SOFT_H, 4.0)
    val g = blur(FloatArray(n) { ((small[it] shr 8) and 255).toFloat() }, SOFT_W, SOFT_H, 4.0)
    val b = blur(FloatArray(n) { (small[it] and 255).toFloat() }, SOFT_W, SOFT_H, 4.0)
    val s = 0.75f
    for (i in 0 until n) {
        val l = 0.213f * r[i] + 0.715f * g[i] + 0.072f * b[i]
        r[i] = (l + s * (r[i] - l)).coerceIn(0f, 255f)
        g[i] = (l + s * (g[i] - l)).coerceIn(0f, 255f)
        b[i] = (l + s * (b[i] - l)).coerceIn(0f, 255f)
    }
    val a = solveAlpha(r, g, b, n, scrim, text, minAlpha, 4.6)
    val sr = (scrim shr 16) and 255; val sg = (scrim shr 8) and 255; val sb = scrim and 255
    val fa = a.toFloat()
    val out = IntArray(n) { i ->
        val rr = ((1 - fa) * r[i] + fa * sr).roundToInt()
        val gg = ((1 - fa) * g[i] + fa * sg).roundToInt()
        val bb = ((1 - fa) * b[i] + fa * sb).roundToInt()
        (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
    }
    return Soft(out, a)
}

fun bandAlpha(full: IntArray, x0: Int, y0: Int, x1: Int, y1: Int, scrim: Int, text: Int): Double {
    val n = (x1 - x0) * (y1 - y0)
    val r = FloatArray(n); val g = FloatArray(n); val b = FloatArray(n)
    var i = 0
    for (y in y0 until y1) for (x in x0 until x1) {
        val p = full[y * W + x]
        r[i] = ((p shr 16) and 255).toFloat(); g[i] = ((p shr 8) and 255).toFloat(); b[i] = (p and 255).toFloat(); i++
    }
    return solveAlpha(r, g, b, n, scrim, text, 0.0, 4.6)
}

class Result(val seed: Int, val softLight: Soft, val softDark: Soft, val top: Double, val card: Double)

fun pipeline(full: IntArray, t: LongArray): Result {
    var t0 = System.nanoTime()
    val area = 112.0 * 112.0
    val scale = sqrt(area / (W * H))
    val aw = (W * scale).roundToInt(); val ah = (H * scale).roundToInt()
    val analysis = downscale(full, W, H, aw, ah)
    t[0] += System.nanoTime() - t0; t0 = System.nanoTime()
    val counts = QuantizerCelebi.quantize(analysis, 128)
    t[1] += System.nanoTime() - t0; t0 = System.nanoTime()
    val dominant = counts.maxByOrNull { it.value }!!.key
    val seed = Score.score(counts, 4, dominant, true)[0]
    t[2] += System.nanoTime() - t0; t0 = System.nanoTime()
    val hct = Hct.fromInt(seed)
    val neutral = TonalPalette.fromHueAndChroma(hct.hue, min(hct.chroma / 8, 6.0))
    val variant = TonalPalette.fromHueAndChroma(hct.hue, min(hct.chroma / 8 + 4, 10.0))
    val tint = TonalPalette.fromHueAndChroma(hct.hue, min(hct.chroma / 3, 12.0))
    val roles = intArrayOf(
        tint.tone(94), neutral.tone(10), neutral.tone(98), neutral.tone(100), variant.tone(30),
        tint.tone(8), neutral.tone(94), neutral.tone(18), neutral.tone(24), variant.tone(80),
        tint.tone(6), neutral.tone(99),
    )
    t[3] += System.nanoTime() - t0; t0 = System.nanoTime()
    val light = soft(full, roles[0], roles[1], 0.40)
    val dark = soft(full, roles[5], roles[6], 0.50)
    t[4] += System.nanoTime() - t0; t0 = System.nanoTime()
    val top = bandAlpha(full, 40, 130, W - 40, 420, roles[10], roles[11])
    val card = bandAlpha(full, 150, 1620, 930, 1720, roles[10], roles[11])
    t[5] += System.nanoTime() - t0
    return Result(seed, light, dark, top, card)
}

fun main(args: Array<String>) {
    val files = File(args[0]).listFiles { f -> f.name.endsWith(".jpg") }!!.sortedBy { it.name }
    val images = files.map { it.name to load(it) }
    val names = arrayOf("analysis downscale", "Celebi 128", "Score", "palettes", "2 soft bitmaps", "2 band solves")
    val cold = LongArray(6)
    val first = pipeline(images[0].second, cold)
    println("cold first run (${images[0].first}), ms: " + names.indices.joinToString { "${names[it]} ${"%.1f".format(cold[it] / 1e6)}" })
    println("check: seed #%06x light a=%.2f dark a=%.2f top a=%.2f card a=%.2f ratio(T10,T98)=%.2f".format(
        first.seed and 0xFFFFFF, first.softLight.alpha, first.softDark.alpha, first.top, first.card, Contrast.ratioOfTones(10.0, 98.0)))
    repeat(3) { images.forEach { pipeline(it.second, LongArray(6)) } }
    val runs = 10
    val warm = LongArray(6)
    repeat(runs) { images.forEach { pipeline(it.second, warm) } }
    val per = runs * images.size
    println("warm mean over $per runs, ms: " + names.indices.joinToString { "${names[it]} ${"%.2f".format(warm[it] / 1e6 / per)}" } +
        " | total ${"%.1f".format(warm.sum() / 1e6 / per)}")
    images.forEach { (name, px) ->
        val r = pipeline(px, LongArray(6))
        println("%-22s seed #%06x H%.0f C%.0f light a=%.2f dark a=%.2f top a=%.2f card a=%.2f".format(
            name, r.seed and 0xFFFFFF, Hct.fromInt(r.seed).hue, Hct.fromInt(r.seed).chroma, r.softLight.alpha, r.softDark.alpha, r.top, r.card))
    }
}
