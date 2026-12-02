package io.github.hazymorning.zuhause.design.media

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.card.CardLevel
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.rememberHint
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * A speaker in the group view of Music: a tap on its name adds it to the group or takes it out;
 * while grouped, its own protected volume slider shows. Without [onToggle] it stays as it is, as
 * the group's leader does. An [error] says under the name why the last change did not take. Rows go
 * in a `SettingsGroup`.
 */
@Composable
public fun SpeakerRow(
    name: String,
    isGrouped: Boolean,
    onToggle: (() -> Unit)?,
    volume: CardLevel,
    modifier: Modifier = Modifier,
    error: String? = null,
) {
    var isHintShown by rememberHint()
    val toggle =
        onToggle?.let { tap ->
            Modifier.toggleable(value = isGrouped, interactionSource = null, indication = null, role = Role.Checkbox) {
                tap()
            }
        }
    Column(modifier = modifier.fillMaxWidth().padding(vertical = Spacing.row)) {
        Row(
            modifier = Modifier.fillMaxWidth().then(toggle ?: Modifier),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
        ) {
            SpeakerName(name = name, isGrouped = isGrouped, modifier = Modifier.weight(1f))
            if (isGrouped) HoldValue(valueText = volume.valueText, isHintShown = isHintShown)
        }
        if (error != null) {
            Text(
                text = error,
                style = Zuhause.type.status,
                colour = Zuhause.colours.warning,
                modifier = Modifier.padding(top = Spacing.status),
            )
        }
        if (isGrouped) {
            Slider(
                value = volume.value,
                onValueChange = volume.onChange,
                description = name,
                valueText = volume.valueText,
                onValueChangeFinished = volume.onChangeFinished,
                isProtected = true,
                onShortTouch = { isHintShown = true },
                modifier = Modifier.padding(top = Spacing.cardSlider + Sizes.thumbBorder),
            )
        }
    }
}

@Composable
private fun SpeakerName(name: String, isGrouped: Boolean, modifier: Modifier) {
    val ink = if (isGrouped) Zuhause.colours.ink else Zuhause.colours.inkMuted
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.buttons),
    ) {
        GlyphIcon(glyph = if (isGrouped) Glyph.Check else Glyph.Plus, tint = ink, size = Sizes.iconSmall)
        Text(text = name, style = Zuhause.type.value, colour = ink)
    }
}

/** A protected slider's value, which says "Hold briefly" for a moment after a short touch. */
@Composable
internal fun HoldValue(valueText: String, isHintShown: Boolean) {
    val colours = Zuhause.colours
    Text(
        text = if (isHintShown) stringResource(R.string.control_hold_value, valueText) else valueText,
        style = Zuhause.type.value,
        colour = if (isHintShown) colours.accent else colours.inkMuted,
    )
}
