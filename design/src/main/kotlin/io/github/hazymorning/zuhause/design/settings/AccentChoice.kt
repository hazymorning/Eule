package io.github.hazymorning.zuhause.design.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.ColourWheel
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Palette
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.colourOfHex
import io.github.hazymorning.zuhause.design.theme.hex
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.selectionRing
import io.github.hazymorning.zuhause.design.theme.tappable
import java.util.Locale

/**
 * The accent, chosen with one tap: a row of swatches, Neutral first, then four calm colours, and last a swatch of every
 * hue, which stands for a colour of the user's own. Each swatch shows the accent as the theme draws it, and the chosen
 * one wears a ring of its colour. While the own colour is chosen, the ways to pick it unfold under the row: a wheel of
 * colours for its hue and how colourful it is, a slider for how light it is, and its hex code to type, such as #3A7D5C,
 * each showing what the others picked. A colour applies once the finger lifts or its code is whole; a line under them
 * says that the app shades a colour where it would not stand out. The own colour picked last comes back when its swatch
 * is chosen again.
 */
@Composable
public fun AccentChoice(selected: Accent, onSelect: (Accent) -> Unit, modifier: Modifier = Modifier) {
    val pick = rememberSaveable(saver = Pick.Saver) { Pick.of((selected as? Accent.Own ?: Accent.FirstOwn).seed) }
    // An own accent chosen elsewhere, or kept from before, is what the ways to pick it show.
    LaunchedEffect(selected) { (selected as? Accent.Own)?.let { pick.follow(it.seed) } }
    val given = givenAccents.indexOf(selected)
    // The own colour is picked while its swatch is the chosen one, and for a colour that is none of the given ones.
    var isOwn by rememberSaveable { mutableStateOf(given < 0) }
    LaunchedEffect(given) { if (given < 0) isOwn = true }
    val names =
        listOf(
            stringResource(R.string.accent_neutral),
            stringResource(R.string.accent_emerald),
            stringResource(R.string.accent_sapphire),
            stringResource(R.string.accent_copper),
            stringResource(R.string.accent_plum),
        )
    val isDark = Zuhause.colours.isDark
    val swatch = SwatchShape
    Column(modifier = modifier.fillMaxWidth()) {
        Row(modifier = Modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.SpaceBetween) {
            givenAccents.forEachIndexed { index, accent ->
                val colour = remember(accent, isDark) { Colours.forTheme(isDark, accent).accent }
                AccentSwatch(
                    name = names[index],
                    isSelected = !isOwn && index == given,
                    ring = colour,
                    onSelect = {
                        isOwn = false
                        onSelect(accent)
                    },
                ) { Modifier.background(colour, swatch) }
            }
            AccentSwatch(
                name = stringResource(R.string.accent_own),
                isSelected = isOwn,
                ring = Zuhause.colours.accent,
                onSelect = {
                    isOwn = true
                    onSelect(Accent.Own(pick.colour))
                },
            ) { Modifier.background(everyHue, swatch) }
        }
        AnimatedVisibility(
            visible = isOwn,
            enter = expandVertically(Motion.fold, expandFrom = Alignment.Top) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold, shrinkTowards = Alignment.Top) + fadeOut(Motion.fade()),
        ) {
            OwnColour(pick = pick, onPicked = { onSelect(Accent.Own(pick.colour)) })
        }
    }
}

// One accent to choose: a swatch with a control's corners drawn by [face], which TalkBack reads by its [name], with the
// [ring] of the chosen one.
@Composable
private fun AccentSwatch(
    name: String,
    isSelected: Boolean,
    ring: Color,
    onSelect: () -> Unit,
    face: () -> Modifier,
) {
    val haptics = rememberHaptics()
    Box(
        modifier =
        Modifier
            .size(Sizes.touch)
            .tappable(
                onTap = {
                    haptics.tick()
                    onSelect()
                },
                role = Role.RadioButton,
            )
            .semantics {
                contentDescription = name
                selected = isSelected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(Sizes.swatch)
                .then(if (isSelected) Modifier.selectionRing(ring, corner = Radii.control) else Modifier)
                .then(face()),
        )
    }
}

// The accents given to choose from besides a colour of one's own: Neutral and the concept's four colours.
private val givenAccents: List<Accent> =
    listOf(Accent.Neutral) + listOf(Palette.emerald, Palette.sapphire, Palette.copper, Palette.plum).map(Accent::Own)

// Every hue around a swatch's middle, calm as the given colours are: what stands for a colour of one's own.
private val everyHue: Brush =
    Brush.sweepGradient((0..HUE_STEPS).map { Color.hsv(it * FULL_TURN / HUE_STEPS, HUE_SATURATION, HUE_VALUE) })

// The ways to pick an own colour: the wheel, the slider of how light it is and the field of its code, and the line
// that says how the app shades it.
@Composable
private fun OwnColour(pick: Pick, onPicked: () -> Unit) {
    val colours = Zuhause.colours
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.group),
        verticalArrangement = Arrangement.spacedBy(Spacing.group),
    ) {
        ColourWheel(
            hue = pick.hue,
            saturation = pick.saturation,
            value = pick.value,
            onPick = { hue, saturation ->
                pick.hue = hue
                pick.saturation = saturation
            },
            onPicked = onPicked,
            description = stringResource(R.string.accent_wheel),
            valueText = pick.colour.hex,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
        LabelledSlider(
            label = stringResource(R.string.accent_brightness),
            valueText = Formats.percentage(percentOf(pick.value), locale),
            value = pick.value,
            onValueChange = { pick.value = it },
            onValueChangeFinished = onPicked,
            track = SliderTrack.Shade(full = Color.hsv(pick.hue, pick.saturation, 1f)),
        )
        HexField(pick = pick, onPicked = onPicked)
        Text(text = stringResource(R.string.accent_shaded), style = Zuhause.type.label, colour = colours.textSecondary)
    }
}

// The own colour's hex code to read and to type: the code of what the wheel and slider pick, and a whole code typed
// picks its colour. A code left unfinished goes back to the colour's own once the field is left.
@Composable
private fun HexField(pick: Pick, onPicked: () -> Unit) {
    val colours = Zuhause.colours
    val focus = LocalFocusManager.current
    val picked by rememberUpdatedState(onPicked)
    val field = rememberTextFieldState(pick.colour.hex)
    LaunchedEffect(field) {
        snapshotFlow { pick.colour.hex }.collect { code -> if (field.code() != code) field.setTextAndPlaceCursorAtEnd(code) }
    }
    LaunchedEffect(field) {
        snapshotFlow { field.code() }.collect { code ->
            val colour = code?.let(::colourOfHex)
            if (colour != null && code != pick.colour.hex) {
                pick.follow(colour)
                picked()
            }
        }
    }
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        Text(
            text = stringResource(R.string.accent_code),
            style = Zuhause.type.body,
            colour = colours.textSecondary,
            modifier = Modifier.weight(1f),
        )
        TextField(
            state = field,
            placeholder = stringResource(R.string.accent_code_example),
            modifier =
            Modifier.width(hexFieldWidth()).onFocusChanged { state ->
                if (!state.isFocused && field.code() == null) field.setTextAndPlaceCursorAtEnd(pick.colour.hex)
            },
            keyboardOptions =
            KeyboardOptions(
                capitalization = KeyboardCapitalization.Characters,
                autoCorrectEnabled = false,
                keyboardType = KeyboardType.Ascii,
                imeAction = ImeAction.Done,
            ),
            onImeAction = { focus.clearFocus() },
            inputTransformation = hexOnly,
            isQuiet = true,
        )
    }
}

// The width of the field for a hex code: [Sizes.hexField], or, where the font has grown, the widest code at the phone's
// font scale with the field's insets, so that no digit of it is ever cut off.
@Composable
private fun hexFieldWidth(): Dp {
    val style = Zuhause.type.body
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer(cacheSize = 0)
    return remember(style, density, measurer) {
        val widest = HEX_CHARS.maxBy { digit -> measurer.measure(digit.toString(), style).size.width }
        val code = measurer.measure(HASH + widest.toString().repeat(HEX_DIGITS), style, maxLines = 1).size.width
        with(density) { maxOf(Sizes.hexField, code.toDp() + Spacing.inset * 2) }
    }
}

// The whole code in the field, with its hash and in capitals, or null while it is not one.
private fun TextFieldState.code(): String? = colourOfHex(text.toString())?.hex

// What a hex code takes: its hash first, if at all, then six digits, in capitals.
private val hexOnly =
    InputTransformation {
        val typed = asCharSequence().toString()
        val digits = typed.removePrefix(HASH).uppercase(Locale.ROOT).filter { Character.digit(it, HEX) >= 0 }
        val kept = (if (typed.startsWith(HASH)) HASH else "") + digits.take(HEX_DIGITS)
        if (kept != typed) replace(0, length, kept)
    }

/**
 * The own colour being picked, as the wheel and the slider set it: its [hue] in degrees, [saturation] and [value], how
 * light it is, each from 0 to 1. They are kept apart rather than as one colour, so that a grey or black keeps the hue
 * it had on the wheel.
 */
@Stable
private class Pick(hue: Float, saturation: Float, value: Float) {
    var hue by mutableFloatStateOf(hue)
    var saturation by mutableFloatStateOf(saturation)
    var value by mutableFloatStateOf(value)

    /** The colour picked, in the whole steps a hex code names. */
    val colour: Color
        get() = Color(Color.hsv(hue.coerceIn(0f, FULL_TURN), saturation, value).toArgb())

    /** Takes [colour], unless it is what is picked already. */
    fun follow(colour: Color) {
        if (colour.hex == this.colour.hex) return
        val hsv = FloatArray(3)
        android.graphics.Color.colorToHSV(colour.toArgb(), hsv)
        hue = hsv[0]
        saturation = hsv[1]
        value = hsv[2]
    }

    companion object {
        fun of(colour: Color): Pick = Pick(0f, 0f, 0f).apply { follow(colour) }

        val Saver =
            listSaver<Pick, Float>(
                save = { listOf(it.hue, it.saturation, it.value) },
                restore = { (hue, saturation, value) -> Pick(hue, saturation, value) },
            )
    }
}

private const val HUE_STEPS = 6
private const val HUE_SATURATION = 0.55f
private const val HUE_VALUE = 0.85f
private const val HASH = "#"
private const val HEX = 16
private const val HEX_DIGITS = 6
private const val HEX_CHARS = "0123456789ABCDEF"
private const val FULL_TURN = 360f

// The shape of an accent to choose.
private val SwatchShape: Shape
    @Composable @ReadOnlyComposable
    get() = rounded(Radii.control)
