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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.design.R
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
import io.github.hazymorning.zuhause.design.theme.Alphas
import io.github.hazymorning.zuhause.design.theme.Colours
import io.github.hazymorning.zuhause.design.theme.Enclosed
import io.github.hazymorning.zuhause.design.theme.Motion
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
 * A device's tile, 144 dp tall like every tile of a grid, so a row's tiles share their lines: the [glyph] (or a
 * [cover]) and the round [action] on one centre line at the top, the [name] and [status] anchored to the bottom, and
 * under them its [control]: a light's brightness folds out while the light is on, a blind shows its position or
 * Open, Stop and Close. A thermostat's tile is its name and state above its target between minus and plus. A tap
 * anywhere else opens the device's sheet. The tile is passive while the device is off and an active, lifted surface
 * while it is on; only the action carries the accent. The screen flips [look] at once on a tap; [isPending] turns a
 * ring around the action until the home confirms, and an [error] takes the status line and tints the tile amber when
 * it did not. A touch too short to move a protected slider, a speaker's volume, says in the status line for a moment
 * that it moves after a brief hold. TalkBack offers its round button, its details and a light's brightness as actions
 * of the tile. A tile that [leadsWithStatus], a speaker's while it plays, shows the status in bold, what plays, and
 * the name thin under it; its [next] button, where given, stands after its action, quiet and without a disc. A tile
 * whose tap does what its round button does, such as a scene's that runs it, names that ([tapLabel]) instead of the
 * details. In edit mode ([isEditing]) the grip stands where the actions were, and a slider rests grey, as edit mode
 * does not move it.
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
) {
    val colours = Zuhause.colours
    ErrorHaptic(error)
    val face by animateColorAsState(face(look, error, colours), Motion.state(), label = "face")
    val icon by animateColorAsState(iconTint(look, colours), Motion.state(), label = "icon")
    val raise by animateFloatAsState(
        if (look == CardLook.Active && error == null) 1f else 0f,
        Motion.state(),
        label = "raise",
    )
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
    val statusColour = if (error == null && hint != null) colours.accent else statusTint(look, error, control, colours)
    val showHint = { isHintShown = true }
    val radius = concentric(Radii.card)
    Enclosed(radius = radius, inset = Spacing.inset) {
        Column(
            modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = Sizes.tile)
                .tappable(onTap = onTap, label = tapLabel ?: stringResource(R.string.control_details))
                .semantics { customActions = actions }
                .raisedBy(raise = raise, face = face, shape = RoundedCornerShape(radius))
                .padding(Spacing.inset),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (control is CardControl.Target) {
                TileText(
                    name = name,
                    status = shownStatus,
                    statusColour = statusColour,
                    look = look,
                    leads = leads,
                )
                CardFeature(
                    control = control,
                    name = name,
                    isEnabled = look != CardLook.Offline,
                    face = face,
                    isActive = look == CardLook.Active && !isEditing,
                )
                return@Column
            }
            Row(
                modifier = Modifier.fillMaxWidth().height(Sizes.action),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                if (cover != null) {
                    Cover(cover)
                } else {
                    Crossfade(targetState = glyph, animationSpec = Motion.fade(), label = "glyph") { shown ->
                        GlyphIcon(glyph = shown, tint = icon, modifier = Modifier.alpha(contentAlpha(look)))
                    }
                }
                GripOr(isEditing = isEditing, grip = { EditGrip() }) {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s)) {
                        Trailing(action = action, look = look, isPending = isPending)
                        if (next != null && !isOffline) {
                            RoundButton(
                                glyph = next.glyph,
                                description = next.description,
                                onTap = next.onTap,
                                tone = RoundTone.Clear,
                            )
                        }
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.m)) {
                TileText(
                    name = name,
                    status = shownStatus,
                    statusColour = statusColour,
                    look = look,
                    leads = leads,
                )
                if (control != null) {
                    CardFeature(
                        control = control,
                        name = name,
                        isEnabled = look != CardLook.Offline,
                        face = face,
                        isActive = look == CardLook.Active && !isEditing,
                        onShortTouch = showHint,
                    )
                }
            }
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
                if (error != null) colours.warningSurface else colours.surfacePassive,
                RoundedCornerShape(concentric(Radii.card)),
            )
            .padding(Spacing.inset),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Box(Modifier.pendingRing(isPending = isPending, colour = colours.inkSecondary)) {
                GlyphIcon(glyph = glyph, tint = colours.ink, size = Sizes.iconSmall)
            }
            if (isEditing) EditGrip()
        }
        Text(
            text = error ?: name,
            style = Zuhause.type.heading,
            colour = if (error != null) colours.warning else colours.ink,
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

private fun contentAlpha(look: CardLook): Float = if (look == CardLook.Offline) Alphas.offline else 1f

// The name in bold over the status, or, where the status [leads], the status in bold, in ink, over the name.
@Composable
private fun TileText(name: String, status: String, statusColour: Color, look: CardLook, leads: Boolean) {
    val colours = Zuhause.colours
    val type = Zuhause.type
    Column(modifier = Modifier.alpha(contentAlpha(look))) {
        if (!leads) Text(text = name, style = type.heading, colour = colours.ink, maxLines = 2)
        Crossfade(
            targetState = status,
            animationSpec = Motion.fade(),
            modifier =
            Modifier
                .then(if (leads) Modifier else Modifier.padding(top = Spacing.xs))
                .semantics { liveRegion = LiveRegionMode.Polite },
            label = "status",
        ) { shown ->
            if (leads) {
                Text(text = shown, style = type.heading, colour = colours.ink, maxLines = 2)
            } else {
                Text(text = shown, style = type.label, colour = statusColour, maxLines = 1)
            }
        }
        if (leads) {
            Text(
                text = name,
                style = type.label,
                colour = colours.inkSecondary,
                maxLines = 1,
                modifier = Modifier.padding(top = Spacing.xs),
            )
        }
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

// The action at the top right; a change between a button and the chevron crossfades.
@Composable
private fun Trailing(action: CardAction, look: CardLook, isPending: Boolean) {
    val tone =
        when (look) {
            CardLook.Active -> RoundTone.On
            CardLook.Warning -> RoundTone.Warning
            CardLook.Inactive, CardLook.Offline -> RoundTone.Off
        }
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
                    tone = tone,
                    isPending = isPending,
                )
            }

            action is CardAction.Hold -> {
                HoldAction(action = action, isWarning = tone == RoundTone.Warning, isPending = isPending)
            }
        }
    }
}

// The lock's round button: a disc fills from its centre while it is held.
@Composable
private fun HoldAction(action: CardAction.Hold, isWarning: Boolean, isPending: Boolean) {
    val colours = Zuhause.colours
    val progress = rememberHoldProgress()
    val disc by animateColorAsState(
        targetValue = if (isWarning) colours.warning else colours.control,
        animationSpec = Motion.state(),
        label = "disc",
    )
    val fill = if (isWarning) colours.onWarning.copy(alpha = HOLD_FILL) else colours.accent
    val ink = if (isWarning) colours.onWarning else colours.inkTertiary
    Box(
        modifier =
        Modifier
            .size(Sizes.action)
            .pendingRing(isPending = isPending, colour = colours.inkSecondary)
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
        GlyphIcon(glyph = Glyph.ChevronRight, tint = Zuhause.colours.inkTertiary, size = Sizes.iconSmall)
    }
}

private fun face(look: CardLook, error: String?, colours: Colours): Color =
    when {
        error != null || look == CardLook.Warning -> colours.warningSurface
        look == CardLook.Active -> colours.surfaceActive
        else -> colours.surfacePassive
    }

// The device's icon stays neutral: ink while on, receding while off. Only amber marks what wants attention.
private fun iconTint(look: CardLook, colours: Colours): Color =
    when (look) {
        CardLook.Active -> colours.ink
        CardLook.Warning -> colours.warning
        CardLook.Inactive, CardLook.Offline -> colours.inkTertiary
    }

// A thermostat that heats or cools says so in the accent, as its tile's one sign of activity.
private fun statusTint(look: CardLook, error: String?, control: CardControl?, colours: Colours): Color =
    when {
        error != null || look == CardLook.Warning -> colours.warning
        look == CardLook.Active && control is CardControl.Target -> colours.accent
        look == CardLook.Active -> colours.inkSecondary
        else -> colours.inkTertiary
    }

private const val HOLD_FILL = 0.35f
private const val HOLD_SWAP = 0.5f
