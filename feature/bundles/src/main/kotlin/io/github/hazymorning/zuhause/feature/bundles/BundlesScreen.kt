package io.github.hazymorning.zuhause.feature.bundles

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.DropdownRow
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.feature.Host
import io.github.hazymorning.zuhause.feature.Pages
import io.github.hazymorning.zuhause.feature.collectUiState
import io.github.hazymorning.zuhause.haclient.BundleRole
import io.github.hazymorning.zuhause.haclient.ControlId

/**
 * The bundles page in the rows of Settings that set the app up, with how many bundles are suggested, else how many
 * are made.
 */
@Composable
internal fun BundlesRow(host: Host, pages: Pages) {
    val counts by host.state.collectUiState { state ->
        bundlesUiState(state).let { it.suggested.size to it.bundles.size }
    }
    val (suggested, made) = counts
    ListRow(
        title = stringResource(R.string.bundles_heading),
        detail =
        when {
            suggested > 0 -> pluralStringResource(R.plurals.settings_bundles_suggested, suggested, suggested)
            made > 0 -> pluralStringResource(R.plurals.settings_bundles_count, made, made)
            else -> null
        },
        mark = RowMark.Next,
        onTap = { pages.open(BundlesKey) },
    )
}

/** The bundles page on its key; a player's row opens that player's page, and a pull down closes it ([onClose]). */
@Composable
internal fun BundlesEntry(host: Host, pages: Pages, onClose: () -> Unit) {
    val state by host.state.collectUiState(::bundlesUiState)
    BundlesScreen(
        state = state,
        onBundle = { host.bundleAll(listOf(it.bundle)) },
        onBundleAll = { host.bundleAll(state.suggested.map { it.bundle }) },
        onOpen = { pages.open(BundleKey(it)) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        onClose = onClose,
    )
}

/** A player's bundle page on its key; it closes once the player is gone. */
@Composable
internal fun BundleEntry(host: Host, pages: Pages, key: BundleKey, onClose: () -> Unit) {
    val state by host.state.collectUiState { bundleEditUiState(it, key.main) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { pages.close(key) }
        return
    }
    BundleScreen(
        state = shown,
        onToggle = { host.toggleBundled(shown, it) },
        onRole = { role, member -> host.setRole(shown, role, member) },
        onTaking = { part, member -> host.toggleTaking(shown, part, member) },
        onDissolve = { host.dissolve(shown.main) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
        onClose = onClose,
    )
}

/**
 * Bundle speakers: the players that look like one speaker or TV several integrations know, each to bundle with a tap
 * or all at once; the user's bundles; then every player in none. A bundle's or a player's row opens its page, where the
 * players it shows as one with are chosen. A pull down closes the page ([onClose]).
 */
@Composable
internal fun BundlesScreen(
    state: BundlesUiState,
    onBundle: (BundleSummary) -> Unit,
    onBundleAll: () -> Unit,
    onOpen: (ControlId) -> Unit,
    contentPadding: PaddingValues,
    onClose: (() -> Unit)? = null,
) {
    TitledList(
        title = stringResource(R.string.bundles_heading),
        subtitle = stringResource(R.string.bundles_subtitle),
        contentPadding = contentPadding,
        onClose = onClose,
    ) {
        if (state.suggested.isNotEmpty()) {
            item(key = SUGGESTED) {
                SettingsSection(
                    title = stringResource(R.string.bundles_suggested),
                    action = stringResource(R.string.bundles_bundle_all).takeIf { state.suggested.size > 1 },
                    onAction = onBundleAll,
                ) {
                    SettingsGroup(
                        rows =
                        state.suggested.map { suggestion ->
                            {
                                key(suggestion.main) {
                                    val bundle = stringResource(R.string.bundles_bundle)
                                    ListRow(
                                        title = suggestion.name,
                                        detail = summaryOf(suggestion),
                                        action = {
                                            TextLink(
                                                text = bundle,
                                                onTap = { onBundle(suggestion) },
                                            )
                                        },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
        if (state.bundles.isNotEmpty()) {
            item(key = BUNDLES) {
                SettingsSection(title = stringResource(R.string.bundles_yours)) {
                    SettingsGroup(
                        rows =
                        state.bundles.map { bundle ->
                            {
                                key(bundle.main) {
                                    ListRow(
                                        title = bundle.name,
                                        detail = summaryOf(bundle),
                                        mark = RowMark.Next,
                                        onTap = { onOpen(bundle.main) },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
        if (state.single.isNotEmpty()) {
            item(key = SINGLE) {
                SettingsSection(title = stringResource(R.string.bundles_single)) {
                    SettingsGroup(
                        rows =
                        state.single.map { player ->
                            {
                                key(player.id) {
                                    ListRow(
                                        title = player.name,
                                        detail = detail(player),
                                        mark = RowMark.Next,
                                        onTap = { onOpen(player.id) },
                                    )
                                }
                            }
                        },
                    )
                }
            }
        }
    }
}

/**
 * A player's bundle: the other players it shows as one with, such as a TV with the amplifier its sound plays through,
 * each as a row that a tap takes in or out at once; the last one out leaves it on its own again. Then who does what:
 * for each part more than one member could take, a row unfolds those that could, to choose the one that takes it, such
 * as the volume ([onRole]), or those that share it, playback and power ([onTaking]). Dissolve ends it. A pull down
 * closes the page ([onClose]).
 */
@Composable
internal fun BundleScreen(
    state: BundleEditUiState,
    onToggle: (ControlId) -> Unit,
    onRole: (BundleRole, ControlId?) -> Unit,
    onTaking: (BundlePart, ControlId) -> Unit,
    onDissolve: () -> Unit,
    contentPadding: PaddingValues,
    onClose: (() -> Unit)? = null,
) {
    TitledList(
        title = state.player.name,
        subtitle = detail(state.player),
        contentPadding = contentPadding,
        onClose = onClose,
    ) {
        item(key = MEMBERS) {
            SettingsSection(title = stringResource(R.string.edit_bundle)) {
                SettingsGroup(
                    rows =
                    state.candidates.map { candidate ->
                        {
                            key(candidate.id) {
                                SpeakerRow(
                                    name = candidate.name,
                                    isGrouped = candidate.id in state.members,
                                    onToggle = { onToggle(candidate.id) },
                                    volume = null,
                                    detail = detail(candidate),
                                )
                            }
                        }
                    },
                )
                Text(
                    text = stringResource(R.string.edit_bundle_caption),
                    style = Zuhause.type.label,
                    colour = Zuhause.colours.textSecondary,
                    modifier = Modifier.padding(top = Spacing.line),
                )
            }
        }
        if (state.parts.isNotEmpty()) {
            item(key = PARTS) {
                SettingsSection(title = stringResource(R.string.edit_bundle_parts)) {
                    SettingsGroup(
                        rows =
                        state.parts.map { choice ->
                            { key(choice.part) { PartRow(choice = choice, onRole = onRole, onTaking = onTaking) } }
                        },
                    )
                }
            }
        }
        if (state.members.isNotEmpty()) {
            item(key = DISSOLVE) {
                WarningButton(
                    text = stringResource(R.string.edit_bundle_dissolve),
                    onTap = onDissolve,
                    modifier = Modifier.padding(horizontal = Spacing.page),
                )
            }
        }
    }
}

/**
 * In a card's or player's sheet in edit mode, its bundle as one row among those that hold everywhere: the players it
 * shows as one with, or the offer to bundle it; a tap opens its bundle page. None for a player that bundles with none.
 */
@Composable
internal fun bundleRows(host: Host, pages: Pages, main: ControlId): List<@Composable () -> Unit> {
    val state by host.state.collectUiState { bundleEditUiState(it, main) }
    val shown = state ?: return emptyList()
    if (shown.candidates.isEmpty()) return emptyList()
    val others = shown.candidates.filter { it.id in shown.members }
    return listOf {
        ListRow(
            title =
            if (others.isEmpty()) {
                stringResource(R.string.edit_bundle_open)
            } else {
                pluralStringResource(R.plurals.edit_bundle_with, others.size, others.size)
            },
            detail = others.joinToString(Formats.SEPARATOR) { it.name }.ifEmpty { null },
            mark = RowMark.Next,
            onTap = { pages.open(BundleKey(main)) },
            isPlain = true,
        )
    }
}

// A part of a bundle as a row that unfolds the members that could take it: to choose the one that takes it, for the
// cover after the choice of what plays, or to take each in or out of those that share it.
@Composable
private fun PartRow(
    choice: PartChoice,
    onRole: (BundleRole, ControlId?) -> Unit,
    onTaking: (BundlePart, ControlId) -> Unit,
) {
    val part = choice.part
    val title = stringResource(partTitle(part))
    val names = labels(choice.members)
    val chosen = choice.members.indices.filter { choice.members[it].id in choice.chosen }
    val role = part.role
    when {
        part.isMany -> {
            val all = if (choice.members.size == 2) R.string.edit_bundle_both else R.string.edit_bundle_all
            DropdownRow(
                label = title,
                options = names,
                chosen = chosen.toSet(),
                summary =
                if (chosen.size == names.size) {
                    stringResource(all)
                } else {
                    chosen.joinToString(", ") { names[it] }
                },
                onToggle = { onTaking(part, choice.members[it].id) },
            )
        }

        role == BundleRole.Cover ->
            DropdownRow(
                label = title,
                options = listOf(stringResource(R.string.edit_bundle_cover_leading)) + names,
                selected = chosen.firstOrNull()?.let { it + 1 } ?: 0,
                onSelect = { onRole(role, choice.members.getOrNull(it - 1)?.id) },
            )

        role != null ->
            DropdownRow(
                label = title,
                options = names,
                selected = chosen.firstOrNull(),
                onSelect = { onRole(role, choice.members[it].id) },
            )
    }
}

// How many players a bundle has and what provides them ("3 players · Google Cast, DLNA").
@Composable
private fun summaryOf(bundle: BundleSummary): String {
    val count = pluralStringResource(R.plurals.bundles_players, bundle.count, bundle.count)
    return listOfNotNull(count, bundle.providers.joinToString(", ").ifEmpty { null }).joinToString(Formats.SEPARATOR)
}

private fun partTitle(part: BundlePart): Int =
    when (part) {
        BundlePart.Playback -> R.string.edit_bundle_playback
        BundlePart.Cover -> R.string.edit_bundle_cover
        BundlePart.Volume -> R.string.edit_bundle_volume
        BundlePart.Sources -> R.string.edit_bundle_sources
        BundlePart.Power -> R.string.edit_bundle_power
        BundlePart.Remote -> R.string.edit_bundle_remote
    }

private const val SUGGESTED = "suggested"
private const val BUNDLES = "bundles"
private const val SINGLE = "single"
private const val MEMBERS = "members"
private const val PARTS = "parts"
private const val DISSOLVE = "dissolve"
