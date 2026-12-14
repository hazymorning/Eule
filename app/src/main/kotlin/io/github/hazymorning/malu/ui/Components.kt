package io.github.hazymorning.malu.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.SwitchColors
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalAccessibilityManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.design.Elevation
import io.github.hazymorning.malu.design.Gestures
import io.github.hazymorning.malu.design.Sizes
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import io.github.hazymorning.malu.ui.theme.Motion
import io.github.hazymorning.malu.ui.theme.ReadingWidth
import io.github.hazymorning.malu.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * A screen of words and switches: on a tablet or a phone on its side it keeps to [ReadingWidth] in the middle, and
 * clear of a navigation bar or a cutout at the side.
 */
@Composable
fun ReadingColumn(content: @Composable () -> Unit) {
    Box(
        Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(Modifier.widthIn(max = ReadingWidth).fillMaxSize()) { content() }
    }
}

@Composable
fun Header(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Column(modifier.fillMaxWidth().statusBarsPadding().padding(top = Space.s)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = Space.s),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (onBack != null) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Back, contentDescription = stringResource(R.string.action_back))
                }
            }
            Spacer(Modifier.weight(1f))
            actions()
        }
        Text(
            title,
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier
                .padding(start = Space.screen, end = Space.screen, top = Space.s)
                .semantics { heading() },
        )
        if (subtitle != null) {
            Text(
                subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaluTheme.palette.inkMuted,
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.s),
            )
        }
        Spacer(Modifier.size(Space.xl))
    }
}

@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = MaluTheme.palette
    val shape = MaterialTheme.shapes.large
    if (onClick != null) {
        Surface(
            onClick = onClick,
            modifier = modifier,
            shape = shape,
            color = palette.surface,
            shadowElevation = palette.cardElevation,
        ) { Column(content = content) }
    } else {
        Surface(modifier = modifier, shape = shape, color = palette.surface, shadowElevation = palette.cardElevation) {
            Column(content = content)
        }
    }
}

@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    subtitleColor: Color? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (subtitle != null) 72.dp else 64.dp).padding(horizontal = Space.xl, vertical = Space.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = MaluTheme.palette.inkMuted)
                Spacer(Modifier.size(Space.l + Space.xs))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = subtitleColor ?: MaluTheme.palette.inkMuted)
                }
            }
            if (trailing != null) {
                Spacer(Modifier.size(Space.m))
                trailing()
            }
        }
    }
    if (onClick != null) {
        Surface(onClick = onClick, modifier = modifier, color = Color.Transparent) { content() }
    } else {
        Box(modifier) { content() }
    }
}

@Composable
fun NavRow(
    title: String,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    subtitle: String? = null,
) {
    val palette = MaluTheme.palette
    ListRow(
        title = title,
        subtitle = subtitle,
        icon = icon,
        onClick = onClick,
        modifier = modifier,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.s)) {
                if (value != null) {
                    Text(
                        value,
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.inkMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.widthIn(max = 168.dp),
                    )
                }
                Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkFaint)
            }
        },
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaluTheme.palette.inkMuted,
        modifier = modifier
            .padding(start = Space.screen + Space.xs, end = Space.screen, top = Space.xl, bottom = Space.m)
            .semantics { heading() },
    )
}

/** The one main action of a screen. While [busy] it keeps its full color, shows a spinner and takes no taps. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    busy: Boolean = false,
) {
    Button(
        onClick = { if (!busy) onClick() },
        modifier = modifier.heightIn(min = Sizes.button),
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = Spacing.inset, vertical = Spacing.row),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = Elevation.none, pressedElevation = Elevation.none),
    ) {
        when {
            busy -> {
                CircularProgressIndicator(
                    color = MaluTheme.palette.onAccent,
                    strokeWidth = Sizes.stroke,
                    modifier = Modifier.size(Sizes.spinner),
                )
                Spacer(Modifier.size(Spacing.inline))
            }
            icon != null -> {
                Icon(icon, contentDescription = null, modifier = Modifier.size(Sizes.glyphSmall))
                Spacer(Modifier.size(Spacing.inline))
            }
        }
        // A large font wraps the label: its lines stay centered, as one line is.
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val palette = MaluTheme.palette
    Row(
        modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(palette.sunken)
            .padding(Space.xs)
            .selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(Space.xs),
    ) {
        options.forEach { (value, label) ->
            val chosen = value == selected
            val background by animateColorAsState(if (chosen) palette.raised else palette.sunken)
            Box(
                Modifier
                    .weight(1f)
                    .heightIn(min = 44.dp)
                    .then(if (chosen && !palette.isDark) Modifier.shadow(1.dp, CircleShape) else Modifier)
                    .clip(CircleShape)
                    .background(background)
                    .selectable(selected = chosen, onClick = { onSelect(value) }, role = Role.RadioButton)
                    .padding(horizontal = Space.s, vertical = Space.s),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    color = if (chosen) palette.ink else palette.inkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
fun SaveBar(dirty: Boolean, onSave: () -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    Box(modifier.fillMaxWidth().padding(horizontal = Spacing.edge, vertical = Spacing.row)) {
        PrimaryButton(
            text = if (dirty) label ?: stringResource(R.string.action_save) else stringResource(R.string.action_saved),
            onClick = onSave,
            enabled = dirty,
            modifier = Modifier.fillMaxWidth().testTag("save"),
        )
    }
}

@Composable
fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_message)) },
        confirmButton = { QuietButton(stringResource(R.string.action_discard), onDiscard) },
        dismissButton = { QuietButton(stringResource(R.string.action_keep_editing), onKeep) },
    )
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true, busy: Boolean = false) {
    TextButton(
        onClick = { if (!busy) onClick() },
        modifier = modifier.heightIn(min = Sizes.touch),
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = Spacing.textButton, vertical = Spacing.reach),
    ) {
        if (busy) {
            CircularProgressIndicator(color = MaluTheme.palette.accent, strokeWidth = Sizes.stroke, modifier = Modifier.size(Sizes.spinner))
            Spacer(Modifier.size(Spacing.inline))
        }
        Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
    }
}

/**
 * A labelled text field: the label above, a helper or the error below, both in line with the text inside it, so that
 * the words of a field share one edge.
 */
@Composable
fun Field(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    hint: String? = null,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    onKeyboardAction: KeyboardActionHandler? = null,
    fieldModifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val palette = MaluTheme.palette
    val colors = TextFieldDefaults.colors(
        focusedTextColor = palette.ink,
        unfocusedTextColor = palette.ink,
        disabledTextColor = palette.inkMuted,
        errorTextColor = palette.ink,
        focusedContainerColor = palette.sunken,
        unfocusedContainerColor = palette.sunken,
        disabledContainerColor = palette.sunken,
        errorContainerColor = palette.dangerSoft,
        focusedIndicatorColor = Color.Transparent,
        unfocusedIndicatorColor = Color.Transparent,
        errorIndicatorColor = Color.Transparent,
        disabledIndicatorColor = Color.Transparent,
        cursorColor = palette.accent,
        errorCursorColor = palette.danger,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
        // Screen readers hear the label as the field's own name instead of as separate text.
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            color = palette.inkMuted,
            modifier = Modifier.padding(horizontal = Spacing.inset).clearAndSetSemantics {},
        )
        TextField(
            state = state,
            modifier = fieldModifier.fillMaxWidth().semantics {
                contentDescription = label
                if (error != null) error(error)
            },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyLarge,
            placeholder = placeholder?.let { { Text(it, style = MaterialTheme.typography.bodyLarge, color = palette.inkFaint) } },
            isError = error != null,
            keyboardOptions = keyboardOptions,
            onKeyboardAction = onKeyboardAction,
            lineLimits = TextFieldLineLimits.SingleLine,
            shape = MaluTheme.fieldShape,
            colors = colors,
            contentPadding = PaddingValues(horizontal = Spacing.inset, vertical = Spacing.row),
        )
        when {
            error != null -> Text(
                error,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.danger,
                modifier = Modifier.padding(horizontal = Spacing.inset),
            )
            hint != null -> Text(
                hint,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.inkMuted,
                modifier = Modifier.padding(horizontal = Spacing.inset),
            )
        }
    }
}

/** A short note in a pill that floats above the page, such as being offline; a tap does what it says. */
@Composable
fun FloatingNote(
    text: String,
    glyph: ImageVector,
    modifier: Modifier = Modifier,
    contentColor: Color = MaluTheme.palette.inkMuted,
    onClick: (() -> Unit)? = null,
) {
    val palette = MaluTheme.palette
    val content: @Composable () -> Unit = {
        Row(
            Modifier.padding(horizontal = Spacing.textButton, vertical = Spacing.reach),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.inline),
        ) {
            Icon(glyph, contentDescription = null, modifier = Modifier.size(Sizes.glyphSmall))
            Text(text, style = MaterialTheme.typography.labelLarge)
        }
    }
    val elevation = if (palette.isDark) Elevation.none else Elevation.float
    if (onClick != null) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = palette.raised,
            contentColor = contentColor,
            shadowElevation = elevation,
            modifier = modifier.heightIn(min = Sizes.touch),
            content = content,
        )
    } else {
        Surface(
            shape = CircleShape,
            color = palette.raised,
            contentColor = contentColor,
            shadowElevation = elevation,
            modifier = modifier.heightIn(min = Sizes.touch),
            content = content,
        )
    }
}

@Composable
fun switchColors(): SwitchColors {
    val palette = MaluTheme.palette
    return SwitchDefaults.colors(
        checkedThumbColor = palette.onAccent,
        checkedTrackColor = palette.accent,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = palette.inkFaint,
        uncheckedTrackColor = palette.sunken,
        uncheckedBorderColor = palette.inkFaint,
    )
}

/**
 * A whole screen's message, in the middle of the room [modifier] leaves it: a glyph or a spinner, a title, what it
 * means where the title does not say it all, and what to do about it. It scrolls where the room is short, so that
 * nothing it says is cut off.
 */
@Composable
fun StateMessage(
    title: String,
    modifier: Modifier = Modifier,
    message: String? = null,
    icon: ImageVector? = null,
    loading: Boolean = false,
    action: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
) {
    val palette = MaluTheme.palette
    BoxWithConstraints(modifier.fillMaxSize()) {
        // On a screen of its own the message scrolls, so that a large font never cuts it off; in a list, which scrolls
        // already, it takes the room the list gives it.
        val room = if (constraints.hasBoundedHeight) {
            Modifier.verticalScroll(rememberScrollState()).heightIn(min = maxHeight)
        } else {
            Modifier.heightIn(min = minHeight)
        }
        Column(
            Modifier
                .fillMaxWidth()
                .then(room)
                .padding(Spacing.screen),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                Modifier.widthIn(max = Sizes.message),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(Spacing.section),
            ) {
                when {
                    loading -> CircularProgressIndicator(color = palette.accent, strokeWidth = Sizes.strokeLarge, modifier = Modifier.size(Sizes.spinnerLarge))
                    icon != null -> Surface(shape = CircleShape, color = palette.accentSoft, modifier = Modifier.size(Sizes.stateMark)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(icon, contentDescription = null, tint = palette.onAccentSoft, modifier = Modifier.size(Sizes.stateGlyph))
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.heading)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.semantics { heading() },
                    )
                    if (message != null) Text(message, style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, textAlign = TextAlign.Center)
                }
            }
            if (action != null || secondary != null) {
                Spacer(Modifier.size(Spacing.action))
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.sibling)) {
                    if (action != null) PrimaryButton(action.first, action.second)
                    if (secondary != null) QuietButton(secondary.first, secondary.second)
                }
            }
        }
    }
}

@Composable
fun Toasts(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val current = state.currentSnackbarData
    val accessibility = LocalAccessibilityManager.current
    var held by remember(current) { mutableStateOf(false) }
    LaunchedEffect(current, held) {
        if (current == null || held) return@LaunchedEffect
        val action = current.visuals.actionLabel != null
        // Material keeps a message with an action until it is answered, which would leave an undo over the screen.
        val wanted = if (action) TOAST_WITH_ACTION else TOAST_SHORT
        delay(accessibility?.calculateRecommendedTimeoutMillis(wanted, containsIcons = false, containsText = true, containsControls = action) ?: wanted)
        current.dismiss()
    }
    AnimatedContent(
        targetState = current,
        transitionSpec = {
            (fadeIn(Motion.enter()) + slideInVertically(Motion.enter()) { it / 2 }) togetherWith
                (fadeOut(Motion.exit()) + slideOutVertically(Motion.exit()) { it / 3 }) using SizeTransform(clip = false)
        },
        contentAlignment = Alignment.BottomCenter,
        modifier = modifier.fillMaxWidth(),
    ) { data ->
        if (data != null) Toast(data, onHold = { held = it })
    }
}

@Composable
private fun Toast(data: SnackbarData, onHold: (Boolean) -> Unit) {
    val palette = MaluTheme.palette
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    val dismiss = stringResource(R.string.action_dismiss)
    Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.edge, vertical = Spacing.row), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = palette.toast,
            contentColor = palette.onToast,
            shadowElevation = if (palette.isDark) Elevation.none else Elevation.toast,
            modifier = Modifier
                .widthIn(max = Sizes.toast)
                .fillMaxWidth()
                .onSizeChanged { width = it.width.coerceAtLeast(1) }
                // Outside the layer that moves, so that the finger is measured on the screen.
                .pointerInput(data) {
                    val slop = viewConfiguration.touchSlop
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        onHold(true)
                        val tracker = VelocityTracker().apply { addPosition(down.uptimeMillis, down.position) }
                        var moved = 0f
                        var dragging = false
                        while (true) {
                            val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val step = change.positionChange().x
                            moved += step
                            if (!dragging && abs(moved) > slop) dragging = true
                            if (dragging) {
                                change.consume()
                                tracker.addPosition(change.uptimeMillis, change.position)
                                scope.launch { offset.snapTo(offset.value + step) }
                            }
                        }
                        onHold(false)
                        if (dragging) {
                            val speed = tracker.calculateVelocity().x
                            val away = abs(offset.value) > width * TOAST_AWAY || abs(speed) > Gestures.TOAST_FLING * density
                            scope.launch {
                                if (away) {
                                    val side = if (offset.value + speed * 0.05f >= 0f) 1f else -1f
                                    offset.animateTo(side * width, Motion.exit())
                                    data.dismiss()
                                } else {
                                    offset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = Spring.StiffnessMediumLow))
                                }
                            }
                        }
                    }
                }
                .graphicsLayer {
                    translationX = offset.value
                    alpha = 1f - (abs(offset.value) / width).coerceIn(0f, 1f) * TOAST_FADE
                }
                .semantics {
                    liveRegion = LiveRegionMode.Polite
                    customActions = listOf(CustomAccessibilityAction(dismiss) { data.dismiss(); true })
                },
        ) {
            val action = data.visuals.actionLabel
            Row(
                Modifier
                    .heightIn(min = Sizes.bar)
                    .padding(start = Spacing.inset, end = if (action != null) Spacing.controlInset else Spacing.inset),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(vertical = Spacing.row),
                )
                if (action != null) {
                    Spacer(Modifier.size(Spacing.trail))
                    TextButton(
                        onClick = data::performAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.toastAction),
                        contentPadding = PaddingValues(horizontal = Spacing.textButton, vertical = Spacing.reach),
                        modifier = Modifier.heightIn(min = Sizes.touch),
                    ) {
                        Text(action, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

private const val TOAST_SHORT = 4_000L
private const val TOAST_WITH_ACTION = 7_000L
private const val TOAST_AWAY = 0.35f
private const val TOAST_FADE = 0.8f
