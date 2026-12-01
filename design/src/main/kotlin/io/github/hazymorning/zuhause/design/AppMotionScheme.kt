package io.github.hazymorning.zuhause.design

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.material3.MotionScheme

/**
 * The motion Material's parts get (foundations 12.3): the sheet rises and settles with `Motion.sheet`,
 * and leaves, with its scrim, with `Motion.sheetEffects`.
 */
internal object AppMotionScheme : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = Motion.sheet()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = Motion.sheet()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = Motion.sheet()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = Motion.sheetEffects()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = Motion.sheetEffects()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = Motion.sheetEffects()
}
