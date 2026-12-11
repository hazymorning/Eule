package io.github.hazymorning.balm.ui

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
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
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
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Motion
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

/** The top of a screen: a way back, the title in plain type and room to breathe; no bar. */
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
                color = BalmTheme.palette.inkMuted,
                modifier = Modifier.padding(start = Space.screen, end = Space.screen, top = Space.s),
            )
        }
        Spacer(Modifier.size(Space.xl))
    }
}

/** A surface that stands out by its tone, and in light mode by a soft shadow; never by a line. */
@Composable
fun Card(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val palette = BalmTheme.palette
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

/** A row inside a [Card]. */
@Composable
fun ListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: ImageVector? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null,
) {
    val content: @Composable () -> Unit = {
        Row(
            Modifier.fillMaxWidth().heightIn(min = if (subtitle != null) 72.dp else 64.dp).padding(horizontal = Space.xl, vertical = Space.l),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                // Quiet like the text beside it: blue is kept for what is chosen and for the main action.
                Icon(icon, contentDescription = null, tint = BalmTheme.palette.inkMuted)
                Spacer(Modifier.size(Space.l + Space.xs))
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(Space.xs)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = BalmTheme.palette.inkMuted)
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

/** A row that opens a page: its icon and name and, quietly at its end, what is set there now. */
@Composable
fun NavRow(title: String, icon: ImageVector, onClick: () -> Unit, modifier: Modifier = Modifier, value: String? = null) {
    val palette = BalmTheme.palette
    ListRow(
        title = title,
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
        color = BalmTheme.palette.inkMuted,
        modifier = modifier
            .padding(start = Space.screen + Space.xs, end = Space.screen, top = Space.xl, bottom = Space.m)
            .semantics { heading() },
    )
}

@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        modifier = modifier.heightIn(min = 52.dp),
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = Space.xl, vertical = Space.m + Space.xs),
        elevation = ButtonDefaults.buttonElevation(defaultElevation = 0.dp, pressedElevation = 0.dp),
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.size(Space.s + Space.xs))
        }
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** A choice of a few options in one quiet row, without borders: the chosen one rests on a raised pill. */
@Composable
fun <T> ChoiceRow(options: List<Pair<T, String>>, selected: T, onSelect: (T) -> Unit, modifier: Modifier = Modifier) {
    val palette = BalmTheme.palette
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

/** The one way to apply what a screen edits: a wide button at its bottom. */
@Composable
fun SaveBar(dirty: Boolean, onSave: () -> Unit, modifier: Modifier = Modifier, label: String? = null) {
    Box(modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.m)) {
        PrimaryButton(
            text = if (dirty) label ?: stringResource(R.string.action_save) else stringResource(R.string.action_saved),
            onClick = onSave,
            enabled = dirty,
            modifier = Modifier.fillMaxWidth().testTag("save"),
        )
    }
}

/** Asks before changes that were not saved are thrown away. */
@Composable
fun DiscardDialog(onDiscard: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        // A dialog is a window of its own, outside the root that exposes test tags.
        modifier = Modifier.semantics { testTagsAsResourceId = true },
        title = { Text(stringResource(R.string.discard_title)) },
        text = { Text(stringResource(R.string.discard_message)) },
        confirmButton = { QuietButton(stringResource(R.string.action_discard), onDiscard, Modifier.testTag("discard")) },
        dismissButton = { QuietButton(stringResource(R.string.action_keep_editing), onKeep) },
    )
}

@Composable
fun QuietButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    TextButton(
        onClick = onClick,
        modifier = modifier.heightIn(min = 48.dp),
        enabled = enabled,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = Space.l + Space.xs, vertical = Space.m),
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

/** A text field on a tonal ground: no outline, no underline. The label sits above it. */
@Composable
fun Field(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    placeholder: String? = null,
    error: String? = null,
    hint: String? = null,
    singleLine: Boolean = true,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    fieldModifier: Modifier = Modifier,
) {
    val palette = BalmTheme.palette
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Space.s)) {
        // The label sits above the field; screen readers hear it as the field's own name instead.
        Text(label, style = MaterialTheme.typography.labelLarge, color = palette.inkMuted, modifier = Modifier.clearAndSetSemantics {})
        TextField(
            value = value,
            onValueChange = onValueChange,
            modifier = fieldModifier.fillMaxWidth().semantics {
                contentDescription = label
                if (error != null) error(error)
            },
            singleLine = singleLine,
            isError = error != null,
            placeholder = placeholder?.let { { Text(it, color = palette.inkFaint) } },
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            shape = RoundedCornerShape(18.dp),
            textStyle = MaterialTheme.typography.bodyLarge,
            colors = TextFieldDefaults.colors(
                focusedContainerColor = palette.sunken,
                unfocusedContainerColor = palette.sunken,
                errorContainerColor = palette.dangerSoft,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                errorIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent,
                cursorColor = palette.accent,
                errorCursorColor = palette.danger,
            ),
        )
        when {
            error != null -> Text(error, style = MaterialTheme.typography.bodyMedium, color = palette.danger)
            hint != null -> Text(hint, style = MaterialTheme.typography.bodyMedium, color = palette.inkFaint)
        }
    }
}

@Composable
fun switchColors(): SwitchColors {
    val palette = BalmTheme.palette
    return SwitchDefaults.colors(
        checkedThumbColor = palette.onAccent,
        checkedTrackColor = palette.accent,
        checkedBorderColor = Color.Transparent,
        uncheckedThumbColor = palette.inkFaint,
        uncheckedTrackColor = palette.sunken,
        uncheckedBorderColor = Color.Transparent,
    )
}

/** A view's message when there is nothing, something went wrong or it is still coming: what and what next. */
@Composable
fun StateMessage(
    title: String,
    message: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    loading: Boolean = false,
    action: Pair<String, () -> Unit>? = null,
    secondary: Pair<String, () -> Unit>? = null,
) {
    val palette = BalmTheme.palette
    Box(modifier.fillMaxSize().padding(Space.screen), contentAlignment = Alignment.Center) {
        Column(
            Modifier.widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Space.l),
        ) {
            when {
                loading -> CircularProgressIndicator(color = palette.accent, strokeWidth = 3.dp, modifier = Modifier.size(36.dp))
                icon != null -> Surface(shape = CircleShape, color = palette.accentSoft) {
                    Icon(icon, contentDescription = null, tint = palette.onAccentSoft, modifier = Modifier.padding(Space.l).size(28.dp))
                }
            }
            Spacer(Modifier.size(Space.xs))
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                textAlign = TextAlign.Center,
                modifier = Modifier.semantics { heading() },
            )
            Text(message, style = MaterialTheme.typography.bodyLarge, color = palette.inkMuted, textAlign = TextAlign.Center)
            if (action != null || secondary != null) {
                Spacer(Modifier.size(Space.s))
                if (action != null) PrimaryButton(action.first, action.second)
                if (secondary != null) QuietButton(secondary.first, secondary.second)
            }
        }
    }
}

/**
 * Short messages at the bottom of a screen, one at a time; a new one takes the place of the last. A message rises
 * softly into place and leaves the same way, a swipe to either side sends it off at once, and it stays while a finger
 * rests on it. One with an action waits longer, and longer still where the system asks for more time to read.
 */
@Composable
fun Toasts(state: SnackbarHostState, modifier: Modifier = Modifier) {
    val current = state.currentSnackbarData
    val accessibility = LocalAccessibilityManager.current
    var held by remember(current) { mutableStateOf(false) }
    LaunchedEffect(current, held) {
        if (current == null || held) return@LaunchedEffect
        val action = current.visuals.actionLabel != null
        // No message waits for ever: Material makes one with an action wait until it is answered, which would leave
        // an undo standing over the screen; it goes after a while like the others, only later.
        val wanted = when (current.visuals.duration) {
            SnackbarDuration.Long -> TOAST_LONG
            else -> if (action) TOAST_WITH_ACTION else TOAST_SHORT
        }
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
    val palette = BalmTheme.palette
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(0f) }
    var width by remember { mutableIntStateOf(1) }
    val dismiss = stringResource(R.string.action_dismiss)
    Box(Modifier.fillMaxWidth().padding(horizontal = Space.l, vertical = Space.m), contentAlignment = Alignment.BottomCenter) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = palette.toast,
            contentColor = palette.onToast,
            shadowElevation = if (palette.isDark) 0.dp else 6.dp,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .testTag("toast")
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
                            val away = abs(offset.value) > width * TOAST_AWAY || abs(speed) > TOAST_FLING.toPx()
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
            Row(
                Modifier.heightIn(min = 56.dp).padding(start = Space.xl, end = Space.s),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    data.visuals.message,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(vertical = Space.m + Space.xs),
                )
                val action = data.visuals.actionLabel
                if (action != null) {
                    Spacer(Modifier.size(Space.s))
                    TextButton(
                        onClick = data::performAction,
                        shape = CircleShape,
                        colors = ButtonDefaults.textButtonColors(contentColor = palette.toastAction),
                        contentPadding = PaddingValues(horizontal = Space.l, vertical = Space.m),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Text(action, style = MaterialTheme.typography.labelLarge)
                    }
                } else {
                    Spacer(Modifier.size(Space.l))
                }
            }
        }
    }
}

// How long a message stays: alone, with an action and long ones, in milliseconds.
private const val TOAST_SHORT = 4_000L
private const val TOAST_WITH_ACTION = 7_000L
private const val TOAST_LONG = 10_000L
// A swipe past this share of its width, or this fast, sends a message off; on its way it fades this much.
private const val TOAST_AWAY = 0.35f
private val TOAST_FLING = 900.dp
private const val TOAST_FADE = 0.8f
