package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.currentCompositeKeyHash
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.Slider
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHint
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
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * How a device card lies: a [Tile], two or more to a row, its icon over its words, as tall as every other tile
 * ([tileHeight]); on one [Line], its icon beside its words, across a row, as tall as its back needs ([lineHeight]) and
 * its words; or [Compact], in half a row, as Home's favourites: its icon beside its name, on one line that ends in an
 * ellipsis where it is longer, over its state, and only as tall as the icon with the card's inset above and under it
 * ([compactHeight]), so that every such card is as tall as the others; while it shows its back, it grows to the room
 * its back needs ([lineHeight]), and shrinks again once it turns back.
 */
public enum class CardForm {
    Tile,
    Line,
    Compact,
}

/**
 * A device's card, in [form]. Its front tells how the device is, and nothing else: the [glyph] in its box, or a
 * [cover], the box in the accent while the device is on; the [name] in bold over the [status], two lines for the name
 * where it needs them and they fit, one in the [CardForm.Compact] form; and a chevron at its end. The card lies on the
 * face that is off while the device is off, and on the accent dimmed to a face while it is on, raised in the light
 * theme ([activeFace]). A tap anywhere turns it over ([FlipCard]). Its back says the status again at its top, with the
 * button that opens the device's sheet ([onOpen]) across from it, and holds the controls under it ([CardControls]):
 * the round [action], such as a switch, play or a lock's hold, after [previous] and before [next] where given; a
 * thermostat's minus and plus or a blind's Open and Close ([control]); and the control's level as a slider, a light's
 * brightness, a speaker's volume or a blind's position, grey while the device is off. One card of a screen shows its
 * back at a time, and it turns back by itself once left alone for a while ([CardTurns]). A device without a control,
 * or one that cannot be reached, has no back: a tap opens its sheet at once, which says what is known of it. A card
 * that [leadsWithStatus], a speaker's while it plays, shows the status in bold, what plays, with the name thin under
 * it. [isPending] turns a ring around the icon and around the action until the home confirms; an [error] takes the
 * status line on either side, in the warning red; a touch too short to move a protected slider says there for a moment
 * that it moves after a brief hold. TalkBack offers the action, the details and a light's brightness on the front as
 * actions of the card. In edit mode ([isEditing]) the card shows its front, with the grip where its chevron stands.
 */
@Composable
public fun DeviceCard(
    glyph: Glyph,
    name: String,
    status: String,
    look: CardLook,
    action: CardAction,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    error: String? = null,
    control: CardControl? = null,
    cover: ImageBitmap? = null,
    leadsWithStatus: Boolean = false,
    previous: CardAction.Tap? = null,
    next: CardAction.Tap? = null,
    isEditing: Boolean = false,
    form: CardForm = CardForm.Tile,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val isOn = look == CardLook.Active
    val face by animateColorAsState(if (isOn) activeFace() else colours.surfaceOff, Motion.state(), label = "face")
    // On a sheet, already lifted itself, a card that is on stays flat.
    val raise by animateFloatAsState(if (isOn && !Zuhause.isOnSurface) 1f else 0f, Motion.state(), label = "raise")
    val isOffline = look == CardLook.Offline
    val level = control?.level
    val hasBack = !isOffline && (hasButtons(action, control, previous, next) || level != null)
    val turn = rememberCardTurn(currentCompositeKeyHash)
    LaunchedEffect(isEditing) { if (isEditing) turn.turnBack() }
    var isHintShown by rememberHint()
    val hint =
        level
            ?.takeIf { isHintShown && it.isProtected }
            ?.let { stringResource(R.string.control_hold_value, it.valueText) }
    // What says something for a moment in place of the status: why a command failed, or how the slider moves.
    val note = error ?: hint
    val shownStatus = note ?: status
    val statusColour = if (note != null) noteColour(error, colours) else statusTint(look, colours)
    // On the back the status leads, in the primary ink, unless it says a problem.
    val backColour = if (note != null || look == CardLook.Warning) statusColour else colours.textPrimary
    val shape = RoundedCornerShape(Radii.card)
    val faceModifier = Modifier.raisedBy(raise = raise, face = face, shape = shape)
    val words =
        CardWords(
            primary = if (leadsWithStatus) shownStatus else name,
            primaryColour = if (leadsWithStatus && note != null) statusColour else colours.textPrimary,
            detail = if (leadsWithStatus) name else shownStatus,
            detailColour = if (leadsWithStatus) colours.textSecondary else statusColour,
        )
    val leading = @Composable { IconOrCover(glyph = glyph, cover = cover, isOn = isOn, isPending = isPending) }
    val trailing = @Composable {
        GripOr(isEditing = isEditing, grip = { EditGrip(tone = cardTone(isOn), size = Sizes.tileAction) }) { Chevron() }
    }
    val actions = cardActions(action = action, control = control, onOpen = onOpen, isOffline = isOffline, next = next)
    val front = @Composable { turning: Modifier ->
        val tap = if (hasBack) turn::turn else onOpen
        val label = stringResource(if (hasBack) R.string.control_turn else R.string.control_details)
        val frontModifier =
            turning
                .then(faceModifier)
                .tappable(onTap = tap, label = label)
                .semantics { customActions = actions }
                .padding(Spacing.inset)
        when (form) {
            CardForm.Tile -> TileFront(leading = leading, trailing = trailing, words = words, modifier = frontModifier)
            CardForm.Line -> {
                LineFront(leading = leading, trailing = trailing, words = words, modifier = frontModifier, lines = 2)
            }

            CardForm.Compact -> {
                LineFront(leading = leading, trailing = trailing, words = words, modifier = frontModifier, lines = 1)
            }
        }
    }
    val back = @Composable { turning: Modifier ->
        val slider =
            level?.let {
                @Composable {
                    Slider(
                        value = it.value,
                        onValueChange = it.onChange,
                        description = name,
                        valueText = it.valueText,
                        onValueChangeFinished = it.onChangeFinished,
                        isProtected = it.isProtected,
                        onShortTouch = { isHintShown = true },
                        isActive = isOn && !isEditing,
                    )
                }
            }
        val buttons =
            if (hasButtons(action, control, previous, next)) {
                @Composable {
                    CardButtons(
                        action = action,
                        control = control,
                        previous = previous,
                        next = next,
                        isOn = isOn,
                        isPending = isPending,
                    )
                }
            } else {
                null
            }
        CardBackFace(
            status = shownStatus,
            statusColour = backColour,
            statusLines = if (form == CardForm.Tile) 2 else 1,
            onOpen = onOpen,
            controls = { CardControls(buttons = buttons, slider = slider, stacks = form == CardForm.Tile) },
            modifier =
            turning
                .then(faceModifier)
                .touchesOf(turn)
                .tappable(onTap = turn::turnBack, label = stringResource(R.string.control_turn_back))
                .padding(Spacing.inset),
        )
    }
    val size =
        when (form) {
            CardForm.Tile -> Modifier.height(tileHeight())
            CardForm.Line -> Modifier.heightIn(min = lineHeight())
            CardForm.Compact -> Modifier.heightIn(min = compactHeight())
        }
    OnSurface(isOn = isOn) {
        FlipCard(
            isTurned = turn.isTurned && hasBack && !isEditing,
            front = front,
            back = back.takeIf { hasBack },
            modifier = modifier.fillMaxWidth().then(size),
            backHeight = lineHeight().takeIf { form == CardForm.Compact },
        )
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
 * A card's icon: [glyph] in the middle of its box ([Sizes.iconBox]), as round as the glyph stands in from its edge, in
 * the accent with the symbol's ink while the device is on ([isOn]), else a control's quiet face with the glyph in the
 * second ink. [isPending] turns a ring around the box until the home confirms.
 */
@Composable
public fun IconBox(glyph: Glyph, isOn: Boolean, modifier: Modifier = Modifier, isPending: Boolean = false) {
    val colours = Zuhause.colours
    val box by animateColorAsState(if (isOn) colours.accent else Zuhause.controlFace, Motion.state(), label = "box")
    val ink by animateColorAsState(if (isOn) colours.onAccent else colours.textSecondary, Motion.state(), label = "ink")
    Box(
        modifier =
        modifier
            .size(Sizes.iconBox)
            .pendingRing(isPending = isPending, colour = colours.textSecondary, corner = Radii.iconBox)
            .background(box, RoundedCornerShape(Radii.iconBox)),
        contentAlignment = Alignment.Center,
    ) {
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = ink)
        }
    }
}

// The words of a card's front: the bold line and the thin one under it, each in its colour.
private class CardWords(val primary: String, val primaryColour: Color, val detail: String, val detailColour: Color)

// A tile's front: the icon and the chevron on one centre line at the top, the words at the foot.
@Composable
private fun TileFront(
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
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
            trailing()
        }
        TileWords(
            modifier = Modifier.weight(1f).padding(top = Spacing.related),
            primary = { Primary(text = words.primary, colour = words.primaryColour, lines = 2) },
            detail = { Detail(text = words.detail, colour = words.detailColour) },
        )
    }
}

// A front on one line: the icon, the words beside it, the bold line on as many [lines] as it needs, and the chevron at
// the end, all on one centre line in the middle of the card's height.
@Composable
private fun LineFront(
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    words: CardWords,
    modifier: Modifier,
    lines: Int,
) {
    Row(
        modifier = modifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) {
            Primary(text = words.primary, colour = words.primaryColour, lines = lines)
            Detail(text = words.detail, colour = words.detailColour)
        }
        trailing()
    }
}

/**
 * The words of a tile, at the foot of the room it is given: the [primary] line, a name or what plays, in two lines
 * where it needs them and they fit, else in one that ends in an ellipsis, and under it the thin [detail] line.
 */
@Composable
private fun TileWords(modifier: Modifier, primary: @Composable () -> Unit, detail: @Composable () -> Unit) {
    Layout(contents = listOf(primary, detail), modifier = modifier) { (primaries, details), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val second = details.firstOrNull()?.measure(Constraints(maxWidth = width))
        val below = if (second == null) 0 else Spacing.line.roundToPx() + second.height
        val room = (height - below).coerceAtLeast(0)
        val shown = primaries.first().measure(Constraints(maxWidth = width, maxHeight = room))
        layout(width, height) {
            shown.place(0, height - below - shown.height)
            second?.place(0, height - second.height)
        }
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

// The bold line, on at most [lines]; a new one, such as the next track, crossfades.
@Composable
private fun Primary(text: String, colour: Color, lines: Int) {
    Crossfade(
        targetState = text,
        animationSpec = Motion.fade(),
        modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        label = "primary",
    ) { shown -> Text(text = shown, style = Zuhause.type.heading, colour = colour, maxLines = lines) }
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
        modifier = Modifier.size(Sizes.iconBox).clip(RoundedCornerShape(Radii.cover)),
    )
}

// The chevron at the end of a card's front, without a disc: the card turns over, or opens.
@Composable
private fun Chevron() {
    GlyphIcon(glyph = Glyph.ChevronRight, tint = Zuhause.colours.textSecondary, size = Sizes.iconSmall)
}

// The state says a real problem in the warning's red: a device that cannot be reached or that is in trouble, such as
// smoke or a stuck vacuum. Else it is the secondary ink, a thermostat's too.
private fun statusTint(look: CardLook, colours: Colours): Color =
    if (look == CardLook.Warning || look == CardLook.Offline) colours.warning else colours.textSecondary

// What stands in the status's place for a moment: an error in the warning red, a hint in the primary ink.
private fun noteColour(error: String?, colours: Colours): Color =
    if (error != null) colours.warning else colours.textPrimary
