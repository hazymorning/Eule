package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.Toggle
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.rounded
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * How a device card lies: a [Tile], two or more to a row, its icon over its words, as tall as every other tile
 * ([tileHeight]); on one [Line], its icon beside its words, across a row; or [Compact], in half a row, as Home's
 * favourites and every scene among cards of other sizes. On a line and compact a card is exactly as tall as its icon
 * with the card's inset above and under it ([compactHeight]), so that every such card is as tall as the others. In
 * every form the name keeps to one line, which ends in an ellipsis where it is longer.
 */
public enum class CardForm {
    Tile,
    Line,
    Compact,
}

/**
 * Whether the card being drawn lies across its whole row: a grid provides it for a card it lays out alone in its row,
 * as a compact one where half a row would leave its name too little room. A card on one line across the row ends in a
 * chevron where nothing else stands at its end, whatever its form, so that every card as wide as the page ends alike.
 */
public val LocalAcrossRow: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { false }

/**
 * A device's card, in [form]. It tells how the device is, and nothing more: what sets the device lies in its sheet,
 * which a tap anywhere on the card opens ([onOpen]), so that a screen of cards stays calm and every control there has
 * the room it needs. The [glyph] in its box, without a face, in the accent while the device is on ([IconBox]), or a
 * [cover]; the [name] in bold on one line over the [status]; and at its end only what is given to stand there ([end]),
 * such as a player's keys, or on a card on one line across the whole row ([CardForm.Line], or [CardForm.Compact] where
 * [LocalAcrossRow] says it lies alone in its row) a chevron, so that its end is not empty room. The card lies on the
 * face that is off while the device is off, and on the accent dimmed to a face while it is on, raised in the light
 * theme ([activeFace]). A card that [leadsWithStatus], a speaker's while it plays, shows the status in bold, what
 * plays, with the name thin under it. [isPending] turns a ring around the icon until the home confirms; an [error]
 * takes the status line, in the warning red. TalkBack offers the device's one [action], such as turning a light on or
 * off, as an action of the card besides opening it, where the device can be reached. A card of what only switches
 * ([isSwitch]), such as a socket, is its switch: a tap runs its [action], turning it over, as a sheet would hold only
 * the switch again, and a long press opens its sheet, for what it reads besides; on one line across the row it ends in
 * the switch ([Toggle]), which tells its state where a chevron would promise more. In edit mode ([isEditing]) the grip
 * stands at its end, in a box as large as the icon's at its start ([CardEnd]), in the place of what stands there
 * otherwise.
 */
@Composable
public fun DeviceCard(
    glyph: Glyph,
    name: String,
    status: String,
    look: CardLook,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    action: CardAction.Tap? = null,
    isPending: Boolean = false,
    error: String? = null,
    cover: ImageBitmap? = null,
    leadsWithStatus: Boolean = false,
    isEditing: Boolean = false,
    form: CardForm = CardForm.Tile,
    end: (@Composable () -> Unit)? = null,
    isSwitch: Boolean = false,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val isOn = look == CardLook.Active
    val quick = action?.takeIf { look != CardLook.Offline }
    val switch = quick?.takeIf { isSwitch }
    val face by animateColorAsState(if (isOn) activeFace() else colours.surfaceOff, Motion.state(), label = "face")
    // On a sheet, already lifted itself, a card that is on stays flat.
    val raise by animateFloatAsState(if (isOn && !Zuhause.isOnSurface) 1f else 0f, Motion.state(), label = "raise")
    val shownStatus = error ?: status
    val statusColour = if (error != null) colours.warning else statusTint(look, colours)
    val words =
        CardWords(
            primary = if (leadsWithStatus) shownStatus else name,
            primaryColour = if (leadsWithStatus && error != null) statusColour else colours.textPrimary,
            detail = if (leadsWithStatus) name else shownStatus,
            detailColour = if (leadsWithStatus) colours.textSecondary else statusColour,
        )
    val leading = @Composable { IconOrCover(glyph = glyph, cover = cover, isOn = isOn, isPending = isPending) }
    val grip = @Composable { CardEnd { EditGrip(tone = gripTone(isOn), size = Sizes.tileAction) } }
    // The card's end is its words' but for what is given to stand there, and for the grip in edit mode; a card across
    // the whole row, which would otherwise end in empty room, ends in a chevron, as a row that opens more does.
    val trailing: (@Composable () -> Unit)? =
        when {
            end != null -> {
                { GripOr(isEditing = isEditing, grip = grip, content = end) }
            }

            isEditing -> {
                grip
            }

            switch != null && (form == CardForm.Line || (form == CardForm.Compact && LocalAcrossRow.current)) -> {
                // The card is the switch already: the one at its end shows its state, and TalkBack reads it once.
                {
                    Toggle(
                        isOn = isOn,
                        onToggle = switch.onTap,
                        description = switch.description,
                        modifier = Modifier.clearAndSetSemantics {},
                        isPending = isPending,
                    )
                }
            }

            form == CardForm.Line || (form == CardForm.Compact && LocalAcrossRow.current) -> {
                {
                    CardEnd {
                        GlyphIcon(glyph = Glyph.ChevronRight, tint = colours.textSecondary, size = Sizes.iconSmall)
                    }
                }
            }

            else -> null
        }
    val size =
        when (form) {
            CardForm.Tile -> Modifier.height(tileHeight())
            CardForm.Line, CardForm.Compact -> Modifier.height(compactHeight())
        }
    val card =
        modifier
            .fillMaxWidth()
            .then(size)
            .raisedBy(raise = raise, face = face, shape = rounded(Radii.card))
            .then(
                if (switch != null) {
                    Modifier.tappable(
                        onTap = switch.onTap,
                        role = Role.Switch,
                        label = switch.description,
                        onLongTap = onOpen,
                        longLabel = stringResource(R.string.control_details),
                    ).semantics { toggleableState = ToggleableState(isOn) }
                } else {
                    Modifier.tappable(onTap = onOpen, label = stringResource(R.string.control_details)).semantics {
                        if (quick != null) {
                            val run = { true.also { quick.onTap() } }
                            customActions = listOf(CustomAccessibilityAction(label = quick.description, action = run))
                        }
                    }
                },
            )
            .padding(Spacing.inset)
    OnSurface(isOn = isOn) {
        when (form) {
            CardForm.Tile -> TileFront(leading = leading, trailing = trailing, words = words, modifier = card)
            CardForm.Line, CardForm.Compact -> {
                LineFront(leading = leading, trailing = trailing, words = words, modifier = card)
            }
        }
    }
}

/**
 * The face of a card whose device is on, where it lies: the accent dimmed to a face ([Colours.surfaceActive]); with the
 * neutral accent, which has no colour to dim, the face that is on, which lies as a sheet's page does on a sheet
 * ([Zuhause.onFace]), so that it stands apart from the sheet's white.
 */
@Composable
public fun activeFace(): Color {
    val colours = Zuhause.colours
    return if (colours.surfaceActive == colours.surfaceOn) Zuhause.onFace else colours.surfaceActive
}

/**
 * A card's icon: [glyph] in the middle of its box ([Sizes.iconBox]), which keeps its place on the card but shows no
 * face, so that the glyph lies on the card itself, a step larger for it ([Sizes.cardGlyph]): in the accent while the
 * device is on ([isOn]), else in the second ink. [isPending] turns a ring around the box until the home confirms.
 */
@Composable
public fun IconBox(glyph: Glyph, isOn: Boolean, modifier: Modifier = Modifier, isPending: Boolean = false) {
    val colours = Zuhause.colours
    val ink by animateColorAsState(if (isOn) colours.accent else colours.textSecondary, Motion.state(), label = "ink")
    Box(
        modifier =
        modifier
            .size(Sizes.iconBox)
            .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = Radii.control),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = ink, size = Sizes.cardGlyph)
        }
    }
}

// The words of a card's front: the bold line and the thin one under it, each in its colour.
private class CardWords(val primary: String, val primaryColour: Color, val detail: String, val detailColour: Color)

// A tile's front: the icon and what stands at its end on one centre line at the top, the words at the foot, the bold
// line, a name or what plays, over the thin one.
@Composable
private fun TileFront(
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
    words: CardWords,
    modifier: Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            leading()
            trailing?.invoke()
        }
        Column(
            modifier = Modifier.weight(1f).padding(top = Spacing.related),
            verticalArrangement = Arrangement.spacedBy(Spacing.line, Alignment.Bottom),
        ) {
            Primary(text = words.primary, colour = words.primaryColour)
            Detail(text = words.detail, colour = words.detailColour)
        }
    }
}

// A front on one line: the icon, the words beside it and what stands at its end where there is anything, all on one
// centre line in the middle of the card's height.
@Composable
private fun LineFront(
    leading: @Composable () -> Unit,
    trailing: (@Composable () -> Unit)?,
    words: CardWords,
    modifier: Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
            Primary(text = words.primary, colour = words.primaryColour)
            Detail(text = words.detail, colour = words.detailColour)
        }
        trailing?.invoke()
    }
}

/**
 * What a card or the docked player starts with: the icon in its box ([IconBox]), in the accent while the device is on
 * ([isOn]), or a [cover] in the box's place, as large and a cover's round; the one fades into the other.
 */
@Composable
internal fun IconOrCover(glyph: Glyph, cover: ImageBitmap?, isOn: Boolean, isPending: Boolean = false) {
    Crossfade(targetState = cover, animationSpec = Motion.fade(), label = "cover") { shown ->
        if (shown != null) {
            Cover(shown)
        } else {
            IconBox(glyph = glyph, isOn = isOn, isPending = isPending)
        }
    }
}

// A failed tap is felt as well as read.
@Composable
internal fun ErrorHaptic(error: String?) {
    val haptics = rememberHaptics()
    LaunchedEffect(error) {
        if (error != null) haptics.reject()
    }
}

// The bold line, on one line; a new one, such as the next track, crossfades.
@Composable
private fun Primary(text: String, colour: Color) {
    Crossfade(
        targetState = text,
        animationSpec = Motion.fade(),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        label = "primary",
    ) { shown -> Text(text = shown, style = Zuhause.type.heading, colour = colour, maxLines = 1) }
}

// The thin line under the bold one: the state, a player's name, or what stands in their place for a moment.
@Composable
private fun Detail(text: String, colour: Color) {
    Crossfade(
        targetState = text,
        animationSpec = Motion.fade(),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        label = "detail",
    ) { shown -> Text(text = shown, style = Zuhause.type.label, colour = colour, maxLines = 1) }
}

@Composable
private fun Cover(cover: ImageBitmap) {
    Image(
        bitmap = cover,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.size(Sizes.iconBox).clip(rounded(Radii.control)),
    )
}

/**
 * The end of a card's first line: a box as large as the icon's at its start ([Sizes.iconBox]), in whose middle stands
 * what it holds, the grip in edit mode, so that it stands as far in from the card's end as the icon from its start, and
 * as far from its top. A room's card keeps its grip in one as well.
 */
@Composable
internal fun CardEnd(content: @Composable () -> Unit) {
    Box(modifier = Modifier.size(Sizes.iconBox), contentAlignment = Alignment.Center) { content() }
}

// The grip's tone on a card: the face that is on, on a card that is on, else raised off the card as a small face.
private fun gripTone(isOn: Boolean): RoundTone = if (isOn) RoundTone.OnFace else RoundTone.Raised

// The state says a real problem in the warning's red: a device that cannot be reached or that is in trouble, such as
// smoke or a stuck vacuum. Else it is the secondary ink, a thermostat's too.
private fun statusTint(look: CardLook, colours: Colours): Color =
    if (look == CardLook.Warning || look == CardLook.Offline) colours.warning else colours.textSecondary
