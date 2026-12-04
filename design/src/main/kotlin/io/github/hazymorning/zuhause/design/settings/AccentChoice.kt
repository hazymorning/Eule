package io.github.hazymorning.zuhause.design.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.percentOf
import io.github.hazymorning.zuhause.design.control.ColourWheel
import io.github.hazymorning.zuhause.design.control.LabelledSlider
import io.github.hazymorning.zuhause.design.control.SliderTrack
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.theme.Accent
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.colourOfHex
import io.github.hazymorning.zuhause.design.theme.hex
import java.util.Locale

/**
 * The accent, as two tabs: Neutral, or a colour of the user's own, the tab chosen in the accent itself. While the own
 * colour is chosen, the ways to pick it lie under the tabs: a wheel of colours for its hue and how colourful it is, a
 * slider for how light it is, and its hex code to type, such as #3A7D5C, each showing what the others picked. A colour
 * applies once the finger lifts or its code is whole; a line under them says that the app shades a colour where it
 * would not stand out. The own colour picked last comes back when the own colour is chosen again.
 */
@Composable
public fun AccentChoice(selected: Accent, onSelect: (Accent) -> Unit, modifier: Modifier = Modifier) {
    val pick = rememberSaveable(saver = Pick.Saver) { Pick.of((selected as? Accent.Own ?: Accent.FirstOwn).seed) }
    // An own accent chosen elsewhere, or kept from before, is what the ways to pick it show.
    LaunchedEffect(selected) { (selected as? Accent.Own)?.let { pick.follow(it.seed) } }
    val isOwn = selected is Accent.Own
    Column(modifier = modifier.fillMaxWidth().padding(bottom = Spacing.m)) {
        Tabs(
            options = listOf(stringResource(R.string.accent_neutral), stringResource(R.string.accent_own)),
            selected = if (isOwn) 1 else 0,
            onSelect = { index -> onSelect(if (index == 0) Accent.Neutral else Accent.Own(pick.colour)) },
        )
        AnimatedVisibility(
            visible = isOwn,
            enter = expandVertically(Motion.state(), expandFrom = Alignment.Top) + fadeIn(Motion.state()),
            exit = shrinkVertically(Motion.state(), shrinkTowards = Alignment.Top) + fadeOut(Motion.state()),
        ) {
            OwnColour(pick = pick, onPicked = { onSelect(Accent.Own(pick.colour)) })
        }
    }
}

// The ways to pick an own colour: the wheel, the slider of how light it is and the field of its code, and the line
// that says how the app shades it.
@Composable
private fun OwnColour(pick: Pick, onPicked: () -> Unit) {
    val colours = Zuhause.colours
    val locale = LocalConfiguration.current.locales[0]
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = Spacing.xl),
        verticalArrangement = Arrangement.spacedBy(Spacing.xl),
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
            face = colours.surfaceOn,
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.l),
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
            Modifier.width(Sizes.hexField).onFocusChanged { state ->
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

private const val HASH = "#"
private const val HEX = 16
private const val HEX_DIGITS = 6
private const val FULL_TURN = 360f
