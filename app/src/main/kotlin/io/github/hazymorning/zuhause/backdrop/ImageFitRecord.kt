package io.github.hazymorning.zuhause.backdrop

import io.github.hazymorning.zuhause.design.palette.ImageFit
import kotlinx.serialization.Serializable

/** An [ImageFit] as stored, its image range as its two ends. */
@Serializable
data class ImageFitRecord(val washAlpha: Float, val roomTopRampEnd: Float, val imageMin: Float, val imageMax: Float) {
    fun toImageFit(): ImageFit =
        ImageFit(washAlpha = washAlpha, roomTopRampEnd = roomTopRampEnd, imageRange = imageMin..imageMax)
}

fun ImageFit.toRecord(): ImageFitRecord =
    ImageFitRecord(
        washAlpha = washAlpha,
        roomTopRampEnd = roomTopRampEnd,
        imageMin = imageRange.start,
        imageMax = imageRange.endInclusive,
    )
