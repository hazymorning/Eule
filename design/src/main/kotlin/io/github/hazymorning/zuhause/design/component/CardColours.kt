package io.github.hazymorning.zuhause.design.component

import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.lerp
import io.github.hazymorning.zuhause.design.Alphas
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Motion
import io.github.hazymorning.zuhause.design.palette.Palette

/**
 * The roles a card draws with (components 3.3). A change of state moves every role together over
 * `Motion.stateChange`, from wherever a running change has got to. Read them in the draw phase.
 */
@Stable
internal class CardColours(initial: Roles) {
    private var from by mutableStateOf(initial)
    private var to by mutableStateOf(initial)
    private val progress = Animatable(1f)

    val fill: Color get() = shown { it.fill }
    val pressedFill: Color get() = shown { it.pressedFill }
    val name: Color get() = shown { it.name }
    val stateLine: Color get() = shown { it.stateLine }
    val icon: Color get() = shown { it.icon }

    /** Error text, outline and mark. */
    val warning: Color get() = shown { it.warning }

    /** The handle's glyph and disc, the cover band's edge. */
    val onFill: Color get() = shown { it.onFill }

    /** The fill that shows an amount: brightness. */
    val amount: Color get() = shown { it.amount }

    /** The dashed outline of a hidden card in edit mode. */
    val hiddenOutline: Color get() = shown { it.hiddenOutline }

    suspend fun animateTo(target: Roles) {
        if (target == to) return
        from =
            Roles(
                fill = fill,
                pressedFill = pressedFill,
                name = name,
                stateLine = stateLine,
                icon = icon,
                warning = warning,
                onFill = onFill,
                amount = amount,
                hiddenOutline = hiddenOutline,
            )
        to = target
        progress.snapTo(0f)
        progress.animateTo(targetValue = 1f, animationSpec = Motion.stateChange())
    }

    private inline fun shown(role: (Roles) -> Color): Color =
        lerp(
            start = role(from),
            stop = role(to),
            fraction = progress.value,
        )

    data class Roles(
        val fill: Color,
        val pressedFill: Color,
        val name: Color,
        val stateLine: Color,
        val icon: Color,
        val warning: Color,
        val onFill: Color,
        val amount: Color,
        val hiddenOutline: Color,
    )
}

@Composable
internal fun rememberCardColours(fill: CardFill, condition: CardCondition): CardColours {
    val target = AppTheme.palette.cardRoles(fill = fill, condition = condition)
    val colours = remember { CardColours(target) }
    LaunchedEffect(target) { colours.animateTo(target) }
    return colours
}

internal fun Palette.cardRoles(fill: CardFill, condition: CardCondition): CardColours.Roles {
    val roles =
        when {
            condition.isUnavailable -> unavailableRoles()
            fill == CardFill.Warning -> warningRoles()
            fill == CardFill.Lit && condition.isDisabled -> litDisabledRoles()
            fill == CardFill.Lit -> litRoles()
            condition.isDisabled -> unlitDisabledRoles()
            else -> unlitRoles()
        }
    // Pending and error outrank pressed (components 0.1): the surface keeps its role.
    return if (condition.isPending || condition.isError) roles.copy(pressedFill = roles.fill) else roles
}

private fun Palette.unlitRoles(): CardColours.Roles =
    CardColours.Roles(
        fill = surface,
        pressedFill = surfacePressed,
        name = onSurface,
        stateLine = onSurfaceMuted,
        icon = onSurface,
        warning = warning,
        onFill = onSurface,
        amount = litFill,
        hiddenOutline = outline,
    )

private fun Palette.unlitDisabledRoles() =
    unlitRoles().copy(fill = surfaceDisabled, pressedFill = surfaceDisabled, icon = onSurfaceMuted)

private fun Palette.litRoles(): CardColours.Roles =
    CardColours.Roles(
        fill = lit,
        pressedFill = litPressed,
        name = onLit,
        stateLine = onLit,
        icon = accentOnLit,
        warning = warningOnLit,
        onFill = onLit,
        amount = litFill,
        hiddenOutline = onLit,
    )

private fun Palette.litDisabledRoles(): CardColours.Roles =
    CardColours.Roles(
        fill = litDisabled,
        pressedFill = litDisabled,
        name = onLitDisabled,
        stateLine = onLitDisabled,
        icon = accentOnLitDisabled,
        warning = warningOnLit,
        onFill = onLitDisabled,
        amount = litFillDisabled,
        hiddenOutline = onLitDisabled,
    )

private fun Palette.unavailableRoles() =
    unlitRoles().copy(fill = Color.Transparent, pressedFill = Color.Transparent, icon = onSurfaceMuted)

private fun Palette.warningRoles(): CardColours.Roles =
    CardColours.Roles(
        fill = warningSurface,
        pressedFill = onWarningSurface.copy(alpha = Alphas.pressedOverlay).compositeOver(warningSurface),
        name = onWarningSurface,
        stateLine = onWarningSurface,
        icon = onWarningSurface,
        warning = onWarningSurface,
        onFill = onWarningSurface,
        amount = litFill,
        hiddenOutline = onWarningSurface,
    )
