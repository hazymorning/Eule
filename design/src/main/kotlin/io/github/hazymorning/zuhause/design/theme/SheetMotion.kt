package io.github.hazymorning.zuhause.design.theme

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.spring
import androidx.compose.material3.MotionScheme

/**
 * The motion Material's sheet gets: it rises and settles on a soft spring, and it and its scrim
 * leave on a stiffer one.
 */
internal object SheetMotion : MotionScheme {
    override fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = settle()

    override fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = settle()

    override fun <T> slowSpatialSpec(): FiniteAnimationSpec<T> = settle()

    override fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = leave()

    override fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = leave()

    override fun <T> slowEffectsSpec(): FiniteAnimationSpec<T> = leave()

    private fun <T> settle(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 500f)

    private fun <T> leave(): FiniteAnimationSpec<T> = spring(dampingRatio = 1f, stiffness = 1600f)
}
