package io.github.hazymorning.zuhause.design.control

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Motion

/**
 * How much of a control shows, by the app's one rule for what it cannot set now: all of it; while what it sets is off
 * (not [isActive]), such as a lamp's brightness while the lamp is off, less ([Alphas.off]), all of it alike, as it
 * still takes a touch, which switches what it sets on; least while it does nothing (not [isEnabled],
 * [Alphas.disabled]). It changes as a state does.
 */
@Composable
internal fun rememberPresence(isEnabled: Boolean = true, isActive: Boolean = true): State<Float> =
    animateFloatAsState(
        targetValue =
        when {
            !isEnabled -> Alphas.disabled
            !isActive -> Alphas.off
            else -> 1f
        },
        animationSpec = Motion.state(),
        label = "presence",
    )
