package io.github.hazymorning.zuhause.design.card

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.unit.Dp
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.disc
import io.github.hazymorning.zuhause.design.control.holdToRun
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.raiseOf
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHint
import io.github.hazymorning.zuhause.design.control.rememberHoldProgress
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Lift
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Radii
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.design.theme.concentric
import io.github.hazymorning.zuhause.design.theme.face
import io.github.hazymorning.zuhause.design.theme.raisedBy
import io.github.hazymorning.zuhause.design.theme.tappable

/**
 * A device's tile, exactly as tall as every other tile at the phone's font scale ([tileHeight]), whatever it shows, and
 * built alike, so that a row of tiles shares its lines: the [glyph] (or a [cover]) and the round [action] on one centre
 * line at the top; under them the [name], in bold; and at the foot, as close under it as a card's second line under
 * its first, one line as tall on every tile ([TileFoot]), which is the tile's [control] as a slider with its value at
 * its end, a light's brightness or a blind's position in per cent, or, where the tile shows no slider, its [status] in
 * words. So a light that is off and one that is on beside it
 * have their names on one line. A thermostat's minus and plus, and the Open and Close of a blind without a position,
 * stand where another tile has its round action, the two on one capsule. The name fits the tile, never the tile the
 * name ([TileWords]): it takes two lines where it needs them and they fit, else one that ends in an ellipsis. A tile's
 * round action is the smaller one ([Sizes.tileAction]). A tile across the row ([isWide]) has the room to set its top on
 * one line, and is only as tall as it needs: the glyph, beside it the name over the [status], always both, and the
 * larger action ([Sizes.action]) at the end, which the two lines weigh against; the slider with its value lies under
 * them. A tap anywhere else opens the device's sheet. The tile lies on the face that is off while the device is off and
 * on the lifted face that is on while it is on, which lies flat on a sheet in the tone of a face that is on there
 * ([Zuhause.onFace]); only the action carries the accent, and the device's icon stays neutral. While the device is off,
 * its action stands raised off the tile as a small face that is on, in quiet focus ([RoundTone.Raised]). The screen
 * flips [look] at once on a tap; [isPending] turns a ring around the action until the home confirms, and an [error]
 * takes the foot, in the warning red, when it did not. TalkBack offers its round button, its details and a light's
 * brightness as actions of the tile. A tile that [leadsWithStatus], a speaker's while it plays, shows the status in
 * bold, what plays, with the name thin under it and its volume at the foot, the volume's value at its end; a touch too
 * short to move that protected slider says in the thin line for a moment that it moves after a brief hold. Its [next]
 * button, where given, stands after its action, without a disc. A tile whose tap does what its round button does, such
 * as a scene's that runs it, names that ([tapLabel]) instead of the details. In edit mode ([isEditing]) the grip stands
 * where the actions were, and a slider rests grey, as edit mode does not move it.
 */
@Composable
public fun DeviceCard(
    glyph: Glyph,
    name: String,
    status: String,
    look: CardLook,
    action: CardAction,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    isPending: Boolean = false,
    error: String? = null,
    control: CardControl? = null,
    cover: ImageBitmap? = null,
    leadsWithStatus: Boolean = false,
    next: CardAction.Tap? = null,
    isEditing: Boolean = false,
    tapLabel: String? = null,
    isWide: Boolean = false,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val isOn = look == CardLook.Active
    // The device's icon is neutral, as what it shows is what the device is: the primary ink while on, else the second.
    val face by animateColorAsState(if (isOn) Zuhause.onFace else colours.surfaceOff, Motion.state(), label = "face")
    val icon by animateColorAsState(
        if (isOn) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "icon",
    )
    // On a sheet, already lifted itself, a tile that is on stays flat.
    val lifts = isOn && !Zuhause.isOnSurface
    val raise by animateFloatAsState(if (lifts) 1f else 0f, Motion.state(), label = "raise")
    val isOffline = look == CardLook.Offline
    val actions =
        cardActions(
            action = action,
            control = control,
            onTap = onTap.takeIf { tapLabel == null },
            isOffline = isOffline,
            next = next,
        )
    var isHintShown by rememberHint()
    val hint = control?.level?.takeIf { isHintShown && it.isProtected }?.let { level ->
        stringResource(R.string.control_hold_value, level.valueText)
    }
    val showHint = { isHintShown = true }
    val slider = control?.shownLevel
    // What says something for a moment in place of the tile's own words: why a tap failed, or how its slider moves.
    val note = error ?: hint
    val noteColour = if (error != null) colours.warning else colours.textPrimary
    // The thin line under the bold one: only a player has it, its name under what plays while its volume has the foot.
    val detail = (note ?: name).takeIf { leadsWithStatus && slider != null }
    val detailColour = if (note == null) colours.textSecondary else noteColour
    // An error takes the foot whole, the slider giving way to it for as long as it shows; a player's, whose thin line
    // says it, keeps its slider.
    val footSlider = slider.takeIf { leadsWithStatus || error == null }
    // The foot in words, where no slider has it: a player's name, or any other tile's state.
    val foot = note ?: if (leadsWithStatus) name else status
    val footColour =
        when {
            note != null -> noteColour
            leadsWithStatus -> colours.textSecondary
            else -> statusTint(look, colours)
        }
    val radius = concentric(Radii.card)
    val leading = @Composable { Leading(glyph = glyph, cover = cover, tint = icon) }
    val trailing = @Composable {
        Trailing(
            action = action,
            look = look,
            isPending = isPending,
            next = next,
            isEditing = isEditing,
            buttons = control?.takeIf { it.isButtons },
            size = if (isWide) Sizes.action else Sizes.tileAction,
        )
    }
    val primary = @Composable { lines: Int ->
        Primary(name = name, status = status, leads = leadsWithStatus, lines = lines)
    }
    val tileFoot = @Composable { footModifier: Modifier ->
        TileFoot(
            slider = footSlider,
            text = foot,
            colour = footColour,
            name = name,
            isEnabled = !isOffline,
            modifier = footModifier,
            face = face,
            isActive = look == CardLook.Active && !isEditing,
            onShortTouch = showHint,
        )
    }
    Enclosed(radius = radius, inset = Spacing.inset) {
        OnSurface(isOn = isOn) {
            // The tile's anatomy: the top line, the name at the foot of the room between, and the line at the foot;
            // across the row, the words beside the glyph on the one line and the slider under them.
            Column(
                modifier =
                modifier
                    .fillMaxWidth()
                    .then(if (isWide) Modifier else Modifier.height(tileHeight()))
                    .tappable(onTap = onTap, label = tapLabel ?: stringResource(R.string.control_details))
                    .semantics { customActions = actions }
                    .raisedBy(raise = raise, face = face, shape = RoundedCornerShape(radius))
                    .padding(Spacing.inset),
            ) {
                if (isWide) {
                    WideLine(leading = leading, trailing = trailing) {
                        primary(1)
                        // Across the row the second line is always there, also over a slider, so that the two lines
                        // weigh against the action beside them: a player's name, or the state in words.
                        if (detail != null) {
                            Detail(text = detail, colour = detailColour)
                        } else {
                            Detail(text = foot, colour = footColour)
                        }
                    }
                    AnimatedVisibility(
                        visible = footSlider != null,
                        enter = expandVertically(Motion.fold, clip = false) + fadeIn(Motion.fade()),
                        exit = shrinkVertically(Motion.fold, clip = false) + fadeOut(Motion.fade()),
                    ) {
                        tileFoot(Modifier.padding(top = Spacing.item))
                    }
                } else {
                    TileHead(leading = leading, trailing = trailing)
                    TileWords(
                        modifier = Modifier.weight(1f).padding(top = Spacing.related),
                        primary = { primary(2) },
                        detail = { if (detail != null) Detail(text = detail, colour = detailColour) },
                    )
                    tileFoot(Modifier.padding(top = Spacing.line))
                }
            }
        }
    }
}

// A tile's top line: the glyph, or a cover, at the start, and its action at the end.
@Composable
private fun TileHead(leading: @Composable () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(Sizes.tileAction),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        leading()
        trailing()
    }
}

// The one line of a tile across the row: the glyph, or a cover, its [words] beside it, one under the other, and its
// action at the end, all on one centre line.
@Composable
private fun WideLine(
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    words: @Composable () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().heightIn(min = Sizes.action),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.item),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.line)) { words() }
        trailing()
    }
}

// What a tile starts with: its glyph, or a cover.
@Composable
private fun Leading(glyph: Glyph, cover: ImageBitmap?, tint: Color) {
    if (cover != null) {
        Cover(cover)
    } else {
        Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = tint)
        }
    }
}

// What a tile ends with: its round action, [size] across, and after it the next button where given, without a disc;
// a thermostat's minus and plus or a blind's Open and Close ([buttons]) in the action's place; or, in edit mode, the
// grip.
@Composable
private fun Trailing(
    action: CardAction,
    look: CardLook,
    isPending: Boolean,
    next: CardAction.Tap?,
    isEditing: Boolean,
    buttons: CardControl?,
    size: Dp,
) {
    GripOr(isEditing = isEditing, grip = { EditGrip(tone = cardTone(look), size = size) }) {
        when {
            look == CardLook.Offline -> Action(action = action, look = look, isPending = isPending, size = size)
            buttons != null -> HeadButtons(control = buttons, isOn = look == CardLook.Active, size = size)
            next != null && action is CardAction.Tap -> {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Action(action = action, look = look, isPending = isPending, size = size)
                    RoundButton(
                        glyph = next.glyph,
                        description = next.description,
                        onTap = next.onTap,
                        tone = RoundTone.Clear,
                        size = size,
                    )
                }
            }
            else -> Action(action = action, look = look, isPending = isPending, size = size)
        }
    }
}

/**
 * The words of a tile, at the foot of the room it is given, so that they stand a fixed way over the line at the tile's
 * foot: the [primary] line, a name or what plays, in two lines where it needs them and they fit, else in one that ends
 * in an ellipsis, and under it the thin [detail] line, where the tile has one.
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
 * A scene's or script's tile: its [glyph] and [name] on a passive tile half as tall as a device's, which runs it when
 * tapped. [isPending] turns a ring around the glyph until the home confirms; an [error] replaces the name's line.
 */
@Composable
public fun SceneTile(
    glyph: Glyph,
    name: String,
    onRun: () -> Unit,
    modifier: Modifier = Modifier,
    description: String = name,
    isPending: Boolean = false,
    error: String? = null,
    isEditing: Boolean = false,
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    Column(
        modifier =
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.tileScene)
            .tappable(onTap = onRun, label = description, isEnabled = !isEditing)
            .face(
                colours.surfaceOff,
                RoundedCornerShape(concentric(Radii.card)),
            )
            .padding(Spacing.inset),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.pendingRing(isPending = isPending, colour = colours.textSecondary)) {
                GlyphIcon(glyph = glyph, tint = colours.textSecondary)
            }
            if (isEditing) EditGrip(tone = RoundTone.Raised, size = Sizes.tileAction)
        }
        Text(
            text = error ?: name,
            style = Zuhause.type.heading,
            colour = if (error != null) colours.warning else colours.textPrimary,
            maxLines = 1,
        )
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

// The bold line, in the primary ink, on at most [lines]: the name, or, where the status [leads], the status, what plays.
@Composable
private fun Primary(name: String, status: String, leads: Boolean, lines: Int) {
    val type = Zuhause.type
    val ink = Zuhause.colours.textPrimary
    if (leads) {
        Crossfade(
            targetState = status,
            animationSpec = Motion.fade(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            label = "status",
        ) { shown -> Text(text = shown, style = type.heading, colour = ink, maxLines = lines) }
    } else {
        Text(text = name, style = type.heading, colour = ink, maxLines = lines)
    }
}

// The thin line under the bold one, or beside the glyph of a tile across the row: a player's name, a wide tile's
// state, or what stands in their place for a moment.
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
        modifier = Modifier.size(Sizes.coverTile).clip(RoundedCornerShape(concentric(Radii.segment))),
    )
}

// The round action, [size] across, in the accent while the device is on or runs; while it is off, raised off the tile
// as a small face that is on, whether it switches or starts something, such as play. It crossfades to the chevron.
@Composable
private fun Action(action: CardAction, look: CardLook, isPending: Boolean, size: Dp) {
    val isChevron = look == CardLook.Offline || action is CardAction.Details
    Crossfade(targetState = isChevron, animationSpec = Motion.fade(), label = "action") { chevron ->
        when {
            chevron || action is CardAction.Details -> {
                Chevron(size)
            }

            action is CardAction.Tap -> {
                RoundButton(
                    glyph = action.glyph,
                    description = action.description,
                    onTap = action.onTap,
                    tone = if (look == CardLook.Active) RoundTone.On else RoundTone.Raised,
                    size = size,
                    isPending = isPending,
                )
            }

            action is CardAction.Hold -> {
                HoldAction(action = action, tone = cardTone(look), isPending = isPending, size = size)
            }
        }
    }
}

// The tone of what stands at a tile's top end where it has no accent: on a tile that is off, raised off it; on one that
// is on, a control's disc on its face.
private fun cardTone(look: CardLook): RoundTone = if (look == CardLook.Active) RoundTone.OnFace else RoundTone.Raised

// A lock's or a garage door's round button, [size] across, in [tone], raised off a tile that is off in the primary
// ink, else a control's disc with its symbol receding: the accent fills it from its centre while it is held.
@Composable
private fun HoldAction(action: CardAction.Hold, tone: RoundTone, isPending: Boolean, size: Dp) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val disc by animateColorAsState(disc(tone, colours, Zuhause.controlFace), Motion.state(), label = "disc")
    val ink by animateColorAsState(
        if (tone == RoundTone.Raised) colours.textPrimary else colours.textSecondary,
        Motion.state(),
        label = "ink",
    )
    val fill = colours.accent
    Box(
        modifier =
        Modifier
            .size(size)
            .pendingRing(isPending = isPending, colour = colours.textSecondary)
            .holdToRun(progress = progress, description = action.description, onHeld = action.onHeld)
            .raisedBy(raise = raiseOf(tone), face = disc, shape = CircleShape, lift = Lift.Control)
            .drawBehind { drawCircle(color = fill, radius = this.size.minDimension / 2 * progress.value) },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (progress.value > HOLD_SWAP) colours.onAccent else ink
        Crossfade(targetState = action.glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = tint, size = Sizes.iconSmall)
        }
    }
}

// The chevron of a card whose tap opens its sheet, ending where an action [size] across would.
@Composable
private fun Chevron(size: Dp) {
    Box(modifier = Modifier.size(size), contentAlignment = Alignment.CenterEnd) {
        GlyphIcon(glyph = Glyph.ChevronRight, tint = Zuhause.colours.textSecondary, size = Sizes.iconSmall)
    }
}

// The state says a real problem in the warning's red: a device that cannot be reached or that is in trouble, such as
// smoke or a stuck vacuum. Else it is the secondary ink, a thermostat's too.
private fun statusTint(look: CardLook, colours: Colours): Color =
    if (look == CardLook.Warning || look == CardLook.Offline) colours.warning else colours.textSecondary

private const val HOLD_SWAP = 0.5f
