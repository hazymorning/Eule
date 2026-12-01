package io.github.hazymorning.zuhause.design.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.IntSize
import kotlin.math.atan2
import kotlin.math.hypot

/** The OKLCH hue (degrees) and chroma a palette is derived from, the chroma already capped. */
@Immutable
public data class Seed(public val hue: Float, public val chroma: Float) {
    public companion object {
        /** Home's generated backdrop, outside the generated rooms' slots. */
        public val Home: Seed = Seed(hue = 75f, chroma = Seeds.generatedChroma)

        /** Connect and the room proposal, until a home exists: the generated hue slot 45° (screens 7). */
        public val Connect: Seed = Seed(hue = 45f, chroma = Seeds.generatedChroma)
    }
}

/**
 * The seed of an image (foundations 9.6.2): k-means in OKLab on the image area-averaged to
 * `Seeds.sampleSize`, the most populous cluster that is neither grey nor near black or white.
 */
public fun seedOf(pixels: IntArray, width: Int, height: Int): Seed {
    val size = Seeds.sampleSize
    val sample = areaAverage(pixels = pixels, size = IntSize(width = width, height = height), cells = size)
    val points = List(size = size.width * size.height) { oklabOf(sample.argbAt(it)) }
    val clusters = kMeans(points)
    val qualified =
        clusters.firstOrNull { (centre, _) ->
            centre.chroma > Seeds.minChroma && centre[0] > Seeds.minLightness && centre[0] < Seeds.maxLightness
        }
    val hue = (qualified ?: clusters.first()).first.hue
    val chroma = if (qualified == null) Seeds.neutralChroma else qualified.first.chroma
    return Seed(hue = hue, chroma = minOf(a = chroma, b = Seeds.chromaCap(hue)))
}

/**
 * The generated seed of every key, in the order of [keys] (foundations 9.6.3): each key prefers the
 * slot of its hash and walks by `Seeds.slotStep` to the first slot that is least used so far, so a
 * key keeps its hue while the keys before it stay.
 */
public fun generatedSeeds(keys: List<String>): Map<String, Seed> {
    val slots = Seeds.generatedHues.size
    val uses = IntArray(slots)
    return keys.associateWith { key ->
        val preferred = (fnv1a(key).toUInt() % slots.toUInt()).toInt()
        val walk = List(slots) { (preferred + it * Seeds.slotStep) % slots }
        val slot = walk.minBy { uses[it] }
        uses[slot]++
        val hue = Seeds.generatedHues[slot]
        Seed(hue = hue, chroma = minOf(a = Seeds.generatedChroma, b = Seeds.chromaCap(hue)))
    }
}

private fun fnv1a(key: String): Int {
    var hash = FNV_OFFSET
    key.codePoints().forEach { hash = (hash xor it) * FNV_PRIME }
    return hash
}

private const val FNV_OFFSET = 0x811C9DC5.toInt()
private const val FNV_PRIME = 0x01000193

// Centres and their sizes, most populous first; equal sizes keep the start order.
private fun kMeans(points: List<DoubleArray>): List<Pair<DoubleArray, Int>> {
    val k = Seeds.clusters
    val sorted = points.sortedWith(compareBy({ it[0] }, { it[1] }, { it[2] }))
    val centres = Array(k) { sorted[((it + HALF) * points.size / k).toInt()].copyOf() }
    val labels = IntArray(points.size) { -1 }
    var iterations = 0
    var moved = true
    while (moved && iterations < Seeds.iterations) {
        moved = false
        points.forEachIndexed { index, point ->
            val nearest = centres.indices.minBy { squaredDistance(first = point, second = centres[it]) }
            if (nearest != labels[index]) moved = true
            labels[index] = nearest
        }
        // An empty cluster keeps its centre.
        for (cluster in 0 until k) {
            val members = points.filterIndexed { index, _ -> labels[index] == cluster }
            if (members.isNotEmpty()) {
                for (axis in 0..2) centres[cluster][axis] = members.sumOf { it[axis] } / members.size
            }
        }
        iterations++
    }
    val sizes = IntArray(k)
    labels.forEach { sizes[it]++ }
    return centres.indices.sortedByDescending { sizes[it] }.map { centres[it] to sizes[it] }
}

private fun squaredDistance(first: DoubleArray, second: DoubleArray): Double =
    (0..2).sumOf { (first[it] - second[it]) * (first[it] - second[it]) }

private val DoubleArray.chroma: Float get() = hypot(x = this[1], y = this[2]).toFloat()

private val DoubleArray.hue: Float get() = Math.toDegrees(atan2(y = this[2], x = this[1])).toFloat().mod(FULL_TURN)

private const val HALF = 0.5

private const val FULL_TURN = 360f
