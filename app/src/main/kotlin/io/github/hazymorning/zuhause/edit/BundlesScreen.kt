package io.github.hazymorning.zuhause.edit

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.BundleKey
import io.github.hazymorning.zuhause.BundlesKey
import io.github.hazymorning.zuhause.HeaderList
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.Dropdown
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.navigation.ScreenHeader
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.BundleRole
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.rememberAdd

/** The bundles page on its key; a player's row opens that player's page. */
@Composable
fun BundlesEntry(app: App, backStack: NavBackStack<NavKey>) {
    val state by app.state.collectUiState(::bundlesUiState)
    val add = rememberAdd(backStack)
    BundlesScreen(
        state = state,
        onBack = { backStack.remove(BundlesKey) },
        onBundle = { app.bundleAll(listOf(it.bundle)) },
        onBundleAll = { app.bundleAll(state.suggested.map { it.bundle }) },
        onOpen = { add(BundleKey(it)) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    )
}

/** A player's bundle page on its key; it closes once the player is gone. */
@Composable
fun BundleEntry(app: App, backStack: NavBackStack<NavKey>, key: BundleKey) {
    val state by app.state.collectUiState { bundleEditUiState(it, key.main) }
    val back = { backStack.remove(key) }
    val shown = state
    if (shown == null) {
        LaunchedEffect(key) { back() }
        return
    }
    BundleScreen(
        state = shown,
        onBack = { back() },
        onToggle = { app.toggleBundled(shown, it) },
        onRole = { role, member -> app.setRole(shown, role, member) },
        onDissolve = { app.dissolve(shown.main) },
        contentPadding = WindowInsets.navigationBars.asPaddingValues(),
    )
}

/**
 * Bundle speakers: the players that look like one speaker or TV several integrations know, each to bundle with a tap
 * or all at once; the user's bundles; then every player in none. A bundle's or a player's row opens its page, where the
 * players it shows as one with are chosen.
 */
@Composable
internal fun BundlesScreen(
    state: BundlesUiState,
    onBack: () -> Unit,
    onBundle: (BundleSummary) -> Unit,
    onBundleAll: () -> Unit,
    onOpen: (ControlId) -> Unit,
    contentPadding: PaddingValues,
) {
    val page = Modifier.padding(horizontal = Spacing.page)
    HeaderList(
        header = {
            ScreenHeader(
                title = stringResource(R.string.bundles_heading),
                subtitle = stringResource(R.string.bundles_subtitle),
                onBack = onBack,
            )
        },
        contentPadding = contentPadding,
    ) {
        if (state.suggested.isNotEmpty()) {
            item(key = SUGGESTED) {
                Part(
                    title = stringResource(R.string.bundles_suggested),
                    action = stringResource(R.string.bundles_bundle_all).takeIf { state.suggested.size > 1 },
                    onAction = onBundleAll,
                    modifier = page,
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
                Part(title = stringResource(R.string.bundles_yours), modifier = page) {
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
                Part(title = stringResource(R.string.bundles_single), modifier = page) {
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
 * each as a row that a tap takes in or out at once; the last one out leaves it on its own again. For each part more
 * than one member could take, such as the volume, a dropdown chooses the member that takes it. Dissolve ends it.
 */
@Composable
internal fun BundleScreen(
    state: BundleEditUiState,
    onBack: () -> Unit,
    onToggle: (ControlId) -> Unit,
    onRole: (BundleRole, ControlId) -> Unit,
    onDissolve: () -> Unit,
    contentPadding: PaddingValues,
) {
    val page = Modifier.padding(horizontal = Spacing.page)
    HeaderList(
        header = { ScreenHeader(title = state.player.name, subtitle = detail(state.player), onBack = onBack) },
        contentPadding = contentPadding,
    ) {
        item(key = MEMBERS) {
            Part(title = stringResource(R.string.edit_bundle), modifier = page) {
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
                    modifier = Modifier.padding(top = Spacing.xs),
                )
            }
        }
        state.roles.forEach { choice ->
            item(key = choice.role.name) {
                val title = stringResource(roleTitle(choice.role))
                Part(title = title, modifier = page) {
                    Dropdown(
                        options = labels(choice.members),
                        selected = choice.selected.takeIf { it >= 0 },
                        onSelect = { onRole(choice.role, choice.members[it].id) },
                        label = title,
                    )
                }
            }
        }
        if (state.members.isNotEmpty()) {
            item(key = DISSOLVE) {
                WarningButton(text = stringResource(R.string.edit_bundle_dissolve), onTap = onDissolve, modifier = page)
            }
        }
    }
}

/**
 * In a card's or player's sheet in edit mode, its bundle as one row: the players it shows as one with, or the offer to
 * bundle it; a tap opens its bundle page ([onOpen]). Nothing for a player that bundles with none.
 */
@Composable
internal fun BundleLink(app: App, main: ControlId, onOpen: (ControlId) -> Unit) {
    val state by app.state.collectUiState { bundleEditUiState(it, main) }
    val shown = state ?: return
    if (shown.candidates.isEmpty()) return
    val others = shown.candidates.filter { it.id in shown.members }
    Field(stringResource(R.string.edit_bundle_title)) {
        SettingsGroup(
            rows =
            listOf {
                ListRow(
                    title =
                    if (others.isEmpty()) {
                        stringResource(R.string.edit_bundle_open)
                    } else {
                        pluralStringResource(R.plurals.edit_bundle_with, others.size, others.size)
                    },
                    detail = others.joinToString(Formats.SEPARATOR) { it.name }.ifEmpty { null },
                    mark = RowMark.Next,
                    onTap = { onOpen(main) },
                )
            },
        )
    }
}

// A part of a page: its header, with an action at its end, then its content.
@Composable
private fun Part(
    title: String,
    modifier: Modifier = Modifier,
    action: String? = null,
    onAction: () -> Unit = {},
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(title = title, action = action, onAction = onAction)
        content()
    }
}

// How many players a bundle has and what provides them ("3 players · Google Cast, DLNA").
@Composable
private fun summaryOf(bundle: BundleSummary): String {
    val count = pluralStringResource(R.plurals.bundles_players, bundle.count, bundle.count)
    return listOfNotNull(count, bundle.providers.joinToString(", ").ifEmpty { null }).joinToString(Formats.SEPARATOR)
}

private fun roleTitle(role: BundleRole): Int =
    when (role) {
        BundleRole.Volume -> R.string.edit_bundle_volume
        BundleRole.Power -> R.string.edit_bundle_power
        BundleRole.Sources -> R.string.edit_bundle_sources
    }

private const val SUGGESTED = "suggested"
private const val BUNDLES = "bundles"
private const val SINGLE = "single"
private const val MEMBERS = "members"
private const val DISSOLVE = "dissolve"
