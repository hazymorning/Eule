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
import io.github.hazymorning.zuhause.design.R
import io.github.hazymorning.zuhause.design.control.ButtonPair
import io.github.hazymorning.zuhause.design.control.PairedButton
import io.github.hazymorning.zuhause.design.control.RoundButton
import io.github.hazymorning.zuhause.design.control.RoundTone
import io.github.hazymorning.zuhause.design.control.holdToRun
import io.github.hazymorning.zuhause.design.control.pendingRing
import io.github.hazymorning.zuhause.design.control.rememberHaptics
import io.github.hazymorning.zuhause.design.control.rememberHint
import io.github.hazymorning.zuhause.design.control.rememberHoldProgress
import io.github.hazymorning.zuhause.design.edit.EditGrip
import io.github.hazymorning.zuhause.design.edit.GripOr
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.icon.GlyphIcon
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Enclosed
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
import kotlin.math.roundToInt

/**
 * A device's tile, exactly as tall as every other tile at the phone's font scale ([tileHeight]), whatever it shows: the
 * [glyph] (or a [cover]) and the round [action] on one centre line at the top; at the foot the [name] and [status],
 * left-aligned, and under them its [control], where it has one: a light's brightness folds out while the light is on, a
 * blind shows its position. A thermostat's minus and plus, and the Open and Close of a blind without a position, stand
 * where another tile has its round action, the two on one capsule. The words fit the tile, never the tile the words
 * ([TileWords]): they keep their gap to the top line, and the name takes two lines where it needs them and they fit,
 * else one that ends in an ellipsis. The status line gives way to a name of two lines where it only says what the
 * slider under it shows, a light's brightness or a blind's position. A tile across the row ([isWide]) has the room to
 * set all of that on one line, and is only as tall as that line: the glyph, beside it the name over the status, and the
 * action at the end, the control under them. A tap anywhere else opens the device's sheet. The tile lies on the face
 * that is off while the device is off and on the lifted face that is on while it is on, which lies flat on a sheet in
 * the tone of a face that is on there ([Zuhause.onFace]); only the action carries the accent, and the device's icon
 * stays neutral. The screen flips [look] at once on a tap; [isPending] turns a ring
 * around the action until the home confirms, and an [error] takes the status line, in the warning red, when it did not.
 * A touch too short to move a protected slider, a speaker's volume, says in the status line for a moment that it moves
 * after a brief hold. TalkBack offers its round button, its details and a light's brightness as actions of the tile. A
 * tile that [leadsWithStatus], a speaker's while it plays, shows the status in bold, what plays, and the name thin
 * under it; its [next] button, where given, shares a capsule with its action. A tile whose tap does
 * what its round button does, such as a scene's that runs it, names that ([tapLabel]) instead of the details. In edit
 * mode ([isEditing]) the grip stands where the actions were, and a slider rests grey, as edit mode does not move it.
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
    val shownStatus = error ?: hint ?: status
    // An error or a hint takes the thin line under the name, also on a tile that leads with its status.
    val leads = leadsWithStatus && error == null && hint == null
    val statusColour = if (error == null && hint != null) colours.textPrimary else statusTint(look, error, colours)
    val showHint = { isHintShown = true }
    // The status line may give way to a name of two lines only where it says what the slider under it shows.
    val slider = control?.shownLevel
    val mayYield = !leads && slider != null && shownStatus == slider.valueText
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
        )
    }
    val primary = @Composable { lines: Int -> Primary(name = name, status = shownStatus, leads = leads, lines = lines) }
    val secondary = @Composable {
        Secondary(name = name, status = shownStatus, statusColour = statusColour, leads = leads)
    }
    Enclosed(radius = radius, inset = Spacing.inset) {
        OnSurface(isOn = isOn) {
            // The tile's anatomy: the top line, the words at the foot of the room between, and the control under them;
            // across the row, the words beside the glyph on the one line.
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
                        secondary()
                    }
                } else {
                    TileHead(leading = leading, trailing = trailing)
                    TileWords(
                        mayYield = mayYield,
                        modifier = Modifier.weight(1f).padding(top = Spacing.m),
                        primary = { primary(2) },
                        secondary = secondary,
                    )
                }
                control?.takeIf { !it.isButtons }?.let { shown ->
                    CardFeature(
                        control = shown,
                        name = name,
                        isEnabled = !isOffline,
                        face = face,
                        isActive = look == CardLook.Active && !isEditing,
                        onShortTouch = showHint,
                    )
                }
            }
        }
    }
}

// A tile's top line: the glyph, or a cover, at the start, and its action at the end.
@Composable
private fun TileHead(leading: @Composable () -> Unit, trailing: @Composable () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().height(Sizes.action),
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
        horizontalArrangement = Arrangement.spacedBy(Spacing.m),
    ) {
        leading()
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Spacing.xs)) { words() }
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

// What a tile ends with: its round action, on one capsule with the next button where given; a thermostat's minus and
// plus or a blind's Open and Close ([buttons]) in their place; or, in edit mode, the grip.
@Composable
private fun Trailing(
    action: CardAction,
    look: CardLook,
    isPending: Boolean,
    next: CardAction.Tap?,
    isEditing: Boolean,
    buttons: CardControl?,
) {
    GripOr(isEditing = isEditing, grip = { EditGrip() }) {
        when {
            look == CardLook.Offline -> Action(action = action, look = look, isPending = isPending)
            buttons != null -> HeadButtons(control = buttons, isRaised = look == CardLook.Active)
            next != null && action is CardAction.Tap -> {
                ButtonPair(
                    start = PairedButton(glyph = action.glyph, description = action.description, onTap = action.onTap),
                    end = PairedButton(glyph = next.glyph, description = next.description, onTap = next.onTap),
                    tone = actionTone(action, look),
                    isPending = isPending,
                )
            }
            else -> Action(action = action, look = look, isPending = isPending)
        }
    }
}

/**
 * The words of a tile, at the foot of the room it is given: the [primary] line, a name or what plays, in two lines
 * where it needs them and they fit, else in one that ends in an ellipsis, and the [secondary] line under it. Where the
 * secondary only repeats what the slider under them shows ([mayYield]), it gives way to a primary that needs two lines,
 * as long as they then fit; else it stays, and the primary ends in an ellipsis on one line.
 */
@Composable
private fun TileWords(
    mayYield: Boolean,
    modifier: Modifier,
    primary: @Composable () -> Unit,
    secondary: @Composable () -> Unit,
) {
    Layout(contents = listOf(primary, secondary), modifier = modifier) { (primaries, secondaries), constraints ->
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val first = primaries.first()
        // The secondary gives way where it may, the primary needs two lines, and its two lines fit the room.
        val yields = mayYield && first.maxIntrinsicWidth(height) > width && first.minIntrinsicHeight(width) <= height
        val second = if (yields) null else secondaries.first().measure(Constraints(maxWidth = width))
        val below = if (second == null) 0 else Spacing.xs.roundToPx() + second.height
        val shown = first.measure(Constraints(maxWidth = width, maxHeight = (height - below).coerceAtLeast(0)))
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
                GlyphIcon(glyph = glyph, tint = colours.textSecondary, size = Sizes.iconSmall)
            }
            if (isEditing) EditGrip()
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

// The thin line under it: the status, in [statusColour]; or, where the status [leads], the name.
@Composable
private fun Secondary(name: String, status: String, statusColour: Color, leads: Boolean) {
    val type = Zuhause.type
    if (leads) {
        Text(text = name, style = type.label, colour = Zuhause.colours.textSecondary, maxLines = 1)
    } else {
        Crossfade(
            targetState = status,
            animationSpec = Motion.fade(),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            label = "status",
        ) { shown -> Text(text = shown, style = type.label, colour = statusColour, maxLines = 1) }
    }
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

// The round action, in the accent while the device is on or runs; while it is off, a switch's symbol recedes and what
// starts something, such as play, keeps the primary ink. A change to the chevron crossfades.
@Composable
private fun Action(action: CardAction, look: CardLook, isPending: Boolean) {
    val isChevron = look == CardLook.Offline || action is CardAction.Details
    Crossfade(targetState = isChevron, animationSpec = Motion.fade(), label = "action") { chevron ->
        when {
            chevron || action is CardAction.Details -> {
                Chevron()
            }

            action is CardAction.Tap -> {
                RoundButton(
                    glyph = action.glyph,
                    description = action.description,
                    onTap = action.onTap,
                    tone = actionTone(action, look),
                    isPending = isPending,
                )
            }

            action is CardAction.Hold -> {
                HoldAction(action = action, isPending = isPending)
            }
        }
    }
}

private fun actionTone(action: CardAction.Tap, look: CardLook): RoundTone =
    when {
        look == CardLook.Active -> RoundTone.On
        action.isSwitch -> RoundTone.Off
        else -> RoundTone.Quiet
    }

// A lock's or a garage door's round button, a control's disc with its symbol receding, locked or not: the accent
// fills it from its centre while it is held.
@Composable
private fun HoldAction(action: CardAction.Hold, isPending: Boolean) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val disc = Zuhause.controlFace
    val fill = colours.accent
    val ink = colours.textSecondary
    Box(
        modifier =
        Modifier
            .size(Sizes.action)
            .pendingRing(isPending = isPending, colour = colours.textSecondary)
            .holdToRun(progress = progress, description = action.description, onHeld = action.onHeld)
            .background(disc, CircleShape)
            .drawBehind { drawCircle(color = fill, radius = size.minDimension / 2 * progress.value) },
        contentAlignment = Alignment.Center,
    ) {
        val tint = if (progress.value > HOLD_SWAP) colours.onAccent else ink
        Crossfade(targetState = action.glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
            GlyphIcon(glyph = shown, tint = tint, size = Sizes.iconSmall)
        }
    }
}

@Composable
private fun Chevron() {
    Box(modifier = Modifier.size(Sizes.action), contentAlignment = Alignment.CenterEnd) {
        GlyphIcon(glyph = Glyph.ChevronRight, tint = Zuhause.colours.textSecondary, size = Sizes.iconSmall)
    }
}

// The status says a real problem in the warning's red: a failed tap, a device that cannot be reached or that is in
// trouble, such as smoke or a stuck vacuum. Else it is the secondary ink, a thermostat's too.
private fun statusTint(look: CardLook, error: String?, colours: Colours): Color =
    when {
        error != null || look == CardLook.Warning || look == CardLook.Offline -> colours.warning
        else -> colours.textSecondary
    }

private const val HOLD_SWAP = 0.5f
