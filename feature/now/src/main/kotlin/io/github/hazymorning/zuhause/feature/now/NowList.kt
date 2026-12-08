package io.github.hazymorning.zuhause.feature.now

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.Chip
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.now.NowRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.theme.Motion
import io.github.hazymorning.zuhause.design.theme.OnSurface
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.Home
import io.github.hazymorning.zuhause.haclient.PendingUpdate
import io.github.hazymorning.zuhause.layout.HomeLayout
import io.github.hazymorning.zuhause.layout.cardShowing
import java.util.Locale

/**
 * The list of what is going on now, which Home's head opens while anything is ([NowRows]). While the list is open, the
 * head turns no further; once nothing is left, it closes.
 */
@Composable
internal fun NowList(host: Host, pages: Pages, onClose: () -> Unit) {
    val model = remember(host) { NowModel.of(host) }
    val state by model.state.collectUiState { it }
    val shown by host.state.collectUiState { it.home to it.layout }
    DisposableEffect(model) {
        model.isListOpen = true
        onDispose { model.isListOpen = false }
    }
    val words = rememberNowWords()
    // The installs asked for that the home has not begun yet.
    var asked by remember { mutableStateOf(emptySet<String>()) }
    Sheet(
        title = words.name(),
        subtitle = words.listSubtitle(state),
        onDismiss = onClose,
        isOpen = !state.isKnown || state.entries.isNotEmpty(),
    ) {
        NowRows(
            state = state,
            words = words,
            opener = { entry -> opener(entry, shown, pages) },
            onWeather = pages::weather,
            onDismiss = model::dismiss,
            asked = asked,
            onInstall = { entry, update ->
                asked = asked + entry.key
                model.install(update) { asked = asked - entry.key }
            },
        )
    }
}

/** What the list of what is going on now says under its title: how many entries it holds, while it holds any. */
internal fun NowWords.listSubtitle(state: NowState): String? = state.entries.size.takeIf { it > 0 }?.let(::count)

/**
 * What is going on now, as its list shows it: each entry as a row ([NowRow]) in the order the head turns through them,
 * and last the weather now, which opens the weather ([onWeather]). A tap on a row opens what [opener] gives for its
 * entry: the card of what it tells of, or the weather it warns of. Swiped aside, a row is dismissed ([onDismiss]): on
 * Home Assistant for everyone where it goes away there, else on this phone until it changes. An update an
 * administrator may install offers to ([onInstall]), and shows how far it has come, from as soon as it is [asked] for.
 * From two entries, "Dismiss all" dismisses each that can be. Rows grow in and shrink away as entries come and go.
 */
@Composable
internal fun NowRows(
    state: NowState,
    words: NowWords,
    opener: (NowEntry) -> (() -> Unit)?,
    onWeather: () -> Unit,
    onDismiss: (List<NowEntry>) -> Unit,
    asked: Set<String>,
    onInstall: (NowEntry, PendingUpdate) -> Unit,
) {
    val entries = state.entries
    val rows = remember { ComingAndGoing(entries) }
    LaunchedEffect(entries) { rows.show(entries) }
    val weather = remember(state, words) { headSlides(state, words, words.today(state.now))[WEATHER_NOW] }
    val dismissible = entries.filter { it.canDismiss }
    Column {
        val entryRows =
            rows.shown.map { row ->
                @Composable {
                    AnimatedVisibility(
                        visibleState = row.presence,
                        enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
                        exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
                    ) {
                        val entry = row.entry
                        val update = (entry.subject as? Subject.Update)?.update?.takeIf { state.isAdmin }
                        EntryRow(
                            entry = entry,
                            state = state,
                            words = words,
                            onOpen = opener(entry),
                            onDismiss = { onDismiss(listOf(entry)) }.takeIf { entry.canDismiss },
                            update = update?.takeIf { it.canInstall },
                            isInstalling = update != null && (update.isInstalling || entry.key in asked),
                            onInstall = { onInstall(entry, it) },
                        )
                    }
                }
            }
        val weatherRow =
            weather?.let { slide ->
                @Composable {
                    NowRow(
                        title = slide.title,
                        text = slide.text,
                        glyph = slide.glyph,
                        tone = slide.tone,
                        onOpen = onWeather,
                    )
                }
            }
        // The rows lie on the quiet face Home's head lies on, which their discs stand raised off in either theme, as
        // they do there.
        OnSurface(isOn = false) {
            SettingsGroup(
                rows = entryRows + listOfNotNull(weatherRow),
                keys = rows.shown.map { it.presence } + listOfNotNull(weatherRow?.let { WEATHER_NOW }),
            )
        }
        AnimatedVisibility(
            visible = entries.size > 1 && dismissible.isNotEmpty(),
            enter = expandVertically(Motion.fold) + fadeIn(Motion.fade()),
            exit = shrinkVertically(Motion.fold) + fadeOut(Motion.fade()),
        ) {
            // The button's gap over it comes and goes with it.
            Box(Modifier.padding(top = Spacing.group)) {
                WideButton(
                    text = stringResource(R.string.now_dismiss_all),
                    onTap = { onDismiss(dismissible) },
                    isQuiet = true,
                )
            }
        }
    }
}

// An entry's row: its title over what it says, or else when it happened, and when it happened beside the title where
// it says anything; for an update the administrator may install, Install, and while it installs how far it has come.
@Composable
private fun EntryRow(
    entry: NowEntry,
    state: NowState,
    words: NowWords,
    onOpen: (() -> Unit)?,
    onDismiss: (() -> Unit)?,
    update: PendingUpdate?,
    isInstalling: Boolean,
    onInstall: (PendingUpdate) -> Unit,
) {
    val said = words.said(entry)
    NowRow(
        title = words.title(entry),
        text = said ?: words.time(entry, state.now),
        glyph = entryGlyph(entry.subject),
        time = said?.let { words.time(entry, state.now) },
        tone = entryTone(entry.subject),
        urgency = entry.severity?.let(::urgencyOf),
        isPending = isInstalling,
        onOpen = onOpen,
        onDismiss = onDismiss,
        action = update?.let { { Install(update = it, isInstalling = isInstalling, onInstall = { onInstall(it) }) } },
    )
}

// What a tap on an entry's row opens: the weather it warns of, else the card of what it tells of, where one shows it.
private fun opener(entry: NowEntry, shown: Pair<Home?, HomeLayout?>, pages: Pages): (() -> Unit)? {
    if (entry.subject is Subject.Wet || entry.subject is Subject.Frost) return pages::weather
    val (home, layout) = shown
    val control = entry.control ?: return null
    val card = home?.let { layout?.cardShowing(control, it) } ?: return null
    return { pages.details(card) }
}

// Install for an update that offers it, and while it installs how far it has come: "Installing · 45 %".
@Composable
private fun Install(update: PendingUpdate, isInstalling: Boolean, onInstall: () -> Unit) {
    if (isInstalling) {
        val locale = Locale.getDefault()
        Text(
            text =
            listOfNotNull(
                stringResource(R.string.now_installing),
                update.progress?.let { Formats.percentage(it, locale) },
            ).joinToString(Formats.SEPARATOR),
            style = Zuhause.type.label,
            colour = Zuhause.colours.textSecondary,
        )
    } else {
        Chip(text = stringResource(R.string.now_install), onTap = onInstall)
    }
}

/**
 * The rows of the list as entries come and go: an entry that comes grows in where it stands, and one that goes stays
 * where it stood while it shrinks away. One that comes back while it goes comes as anew. The rows there as the list
 * opens are there at once.
 */
@Stable
internal class ComingAndGoing(entries: List<NowEntry>) {
    var shown: List<ShownRow> by mutableStateOf(entries.map { ShownRow(it, MutableTransitionState(true)) })
        private set

    fun show(entries: List<NowEntry>) {
        val staying = shown.filter { it.presence.targetState }.associateBy { it.entry.key }
        val keys = entries.mapTo(mutableSetOf()) { it.key }
        val next =
            entries.mapTo(mutableListOf()) { entry ->
                staying[entry.key]?.let { ShownRow(entry, it.presence) }
                    ?: ShownRow(entry, MutableTransitionState(false).apply { targetState = true })
            }
        // Each that goes stays after the row it followed, until it is gone.
        shown.forEachIndexed { index, row ->
            val isGoing = row.entry.key !in keys && !(row.presence.isIdle && !row.presence.currentState)
            if (!isGoing) return@forEachIndexed
            row.presence.targetState = false
            val above = shown.getOrNull(index - 1)
            val before = above?.let { next.indexOfFirst { it.presence === above.presence } } ?: -1
            next.add(before + 1, row)
        }
        shown = next
    }
}

// A row of the list: the [entry] it shows, and how far it is there.
internal class ShownRow(val entry: NowEntry, val presence: MutableTransitionState<Boolean>)
