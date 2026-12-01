package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.IndicationNodeFactory
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.util.lerp
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.Sizes
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/**
 * The pressed state of every pressable component (components 1.2): the content scales to
 * `Sizes.pressedScale` about its centre. It draws nothing else; no ripple, no state layer. Each
 * component lerps its own surface to its pressed role with [rememberPressFraction].
 */
public object PressIndication : IndicationNodeFactory {
    override fun create(interactionSource: InteractionSource): DelegatableNode = Node(interactionSource)

    override fun equals(other: Any?): Boolean = other === this

    override fun hashCode(): Int = System.identityHashCode(this)

    private class Node(private val interactionSource: InteractionSource) :
        Modifier.Node(),
        DrawModifierNode {
        private val fraction = Animatable(0f)

        override fun onAttach() {
            coroutineScope.launch { followPresses(interactionSource = interactionSource, fraction = fraction) }
        }

        override fun ContentDrawScope.draw() {
            val scale = lerp(start = 1f, stop = Sizes.pressedScale, fraction = fraction.value)
            val content = this
            scale(scale) { content.drawContent() }
        }
    }
}

/**
 * How far [interactionSource] is pressed, 0 at rest and 1 pressed, animated like the
 * [PressIndication] that draws the same press. Read it in the draw phase only, so a press
 * recomposes nothing.
 */
@Composable
public fun rememberPressFraction(interactionSource: InteractionSource): () -> Float {
    val fraction = remember(interactionSource) { Animatable(0f) }
    LaunchedEffect(interactionSource) { followPresses(interactionSource = interactionSource, fraction = fraction) }
    return { fraction.value }
}

// In over Motion.pressIn, out over Motion.pressOut; a press released early still shows its whole
// way in first. A press that turns into another gesture returns to rest at once.
internal suspend fun followPresses(interactionSource: InteractionSource, fraction: Animatable<Float, *>) =
    coroutineScope {
        var pressIn: Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressIn = launch { fraction.animateTo(targetValue = 1f, animationSpec = Motion.pressIn()) }
                }

                is PressInteraction.Release -> {
                    val running = pressIn
                    launch {
                        running?.join()
                        fraction.animateTo(targetValue = 0f, animationSpec = Motion.pressOut())
                    }
                }

                is PressInteraction.Cancel -> {
                    pressIn?.cancel()
                    launch { fraction.snapTo(0f) }
                }
            }
        }
    }
