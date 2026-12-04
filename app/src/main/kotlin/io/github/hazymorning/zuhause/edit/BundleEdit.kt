package io.github.hazymorning.zuhause.edit

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.App
import io.github.hazymorning.zuhause.AppState
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.change
import io.github.hazymorning.zuhause.collectUiState
import io.github.hazymorning.zuhause.design.Formats
import io.github.hazymorning.zuhause.design.control.Tabs
import io.github.hazymorning.zuhause.design.media.SpeakerRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.BundleRole
import io.github.hazymorning.zuhause.haclient.CardType
import io.github.hazymorning.zuhause.haclient.ControlId
import io.github.hazymorning.zuhause.haclient.PlayerBundle
import io.github.hazymorning.zuhause.haclient.bundleOf
import io.github.hazymorning.zuhause.haclient.memberFor
import io.github.hazymorning.zuhause.haclient.membersFor
import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.bundles
import io.github.hazymorning.zuhause.media.PlayerUiState
import io.github.hazymorning.zuhause.media.player

/**
 * A player's bundle in edit mode: the other players [main] can show as one with, those in its room first, its
 * [members] among them; and each part that more than one member could take ([roles]). [stored] is the bundle as the
 * user made it, with members the home lacks now.
 */
internal data class BundleEditUiState(
    val main: ControlId,
    val candidates: List<PlayerUiState>,
    val members: List<ControlId>,
    val roles: List<RoleChoice>,
    val stored: PlayerBundle?,
)

/** A part of a bundle that more than one of its [members] could take, and the one that takes it ([selected]). */
internal data class RoleChoice(val role: BundleRole, val members: List<PlayerUiState>, val selected: Int)

/** [main]'s bundle as its edit page shows it; null for a player that bundles with none, such as a group player. */
internal fun bundleEditUiState(state: AppState, main: ControlId): BundleEditUiState? {
    val home = state.home ?: return null
    val player = player(state, main)?.takeIf { !it.capabilities.isGroup } ?: return null
    val bundle = home.bundleOf(main)
    val members = bundle?.members.orEmpty()
    val candidates =
        home.controls.values
            .filter { it.id != main && it.cardType == CardType.Media && !it.capabilities.isGroup }
            .filter { it.id in members || (!it.isAuxiliary && it.bundle.isEmpty()) }
            .mapNotNull { player(state, it.id) }
            .sortedBy { it.room != player.room }
    val roles =
        bundle?.let { held ->
            BundleRole.entries.mapNotNull { role ->
                val able = home.membersFor(held, role).mapNotNull { id -> (candidates + player).find { it.id == id } }
                val taking = home.memberFor(held, role)
                RoleChoice(role, able, able.indexOfFirst { it.id == taking }).takeIf { able.size > 1 }
            }
        }
    return BundleEditUiState(
        main = main,
        candidates = candidates,
        members = members,
        roles = roles.orEmpty(),
        stored = state.changes.changes.bundles().find { it.main == main },
    )
}

/**
 * The players [main] shows as one with, in edit mode, such as a TV with the amplifier its sound plays through: each
 * other player as a row, where it is and what provides it under its name, which a tap takes in or out at once; the last
 * one out leaves [main] on its own again. For each part more than one member could take, such as the volume, tabs
 * choose the member that takes it. Nothing for a player with no other to bundle with.
 */
@Composable
internal fun BundleField(app: App, main: ControlId) {
    val state by app.state.collectUiState { bundleEditUiState(it, main) }
    val shown = state ?: return
    if (shown.candidates.isEmpty()) return
    Field(stringResource(R.string.edit_bundle)) {
        Text(
            text = stringResource(R.string.edit_bundle_caption),
            style = Zuhause.type.label,
            colour = Zuhause.colours.inkSecondary,
        )
        SettingsGroup(
            rows =
            shown.candidates.map { candidate ->
                {
                    key(candidate.id) {
                        SpeakerRow(
                            name = candidate.name,
                            isGrouped = candidate.id in shown.members,
                            onToggle = { app.toggleBundled(shown, candidate.id) },
                            volume = null,
                            detail = detail(candidate),
                        )
                    }
                }
            },
        )
    }
    shown.roles.forEach { choice ->
        Field(stringResource(roleTitle(choice.role))) {
            Tabs(
                options = labels(choice.members),
                selected = choice.selected.takeIf { it >= 0 },
                onSelect = { app.setRole(shown, choice.role, choice.members[it].id) },
            )
        }
    }
}

// Takes [member] into the bundle or out of it; a bundle of fewer than two is none.
private fun App.toggleBundled(shown: BundleEditUiState, member: ControlId) {
    val stored = shown.stored?.members ?: listOf(shown.main)
    val next = if (member in shown.members) stored - member else stored + member
    val roles = shown.stored?.roles.orEmpty().filterValues { it in next }
    change(
        if (next.size < 2) {
            LayoutChange.Unbundle(shown.main)
        } else {
            LayoutChange.Bundle(PlayerBundle(main = shown.main, members = next, roles = roles))
        },
    )
}

private fun App.setRole(shown: BundleEditUiState, role: BundleRole, member: ControlId) {
    val stored = shown.stored ?: return
    change(LayoutChange.Bundle(stored.copy(roles = stored.roles + (role to member))))
}

// Where a player is and what provides it ("Living Room · Google Cast").
private fun detail(player: PlayerUiState): String? =
    listOfNotNull(player.room, provider(player)).joinToString(Formats.SEPARATOR).ifEmpty { null }

private fun roleTitle(role: BundleRole): Int =
    when (role) {
        BundleRole.Volume -> R.string.edit_bundle_volume
        BundleRole.Power -> R.string.edit_bundle_power
        BundleRole.Sources -> R.string.edit_bundle_sources
    }

// The members by name; two of one name, as one speaker in two integrations, each with what provides it.
private fun labels(players: List<PlayerUiState>): List<String> {
    val repeated = players.groupingBy { it.name }.eachCount().filterValues { it > 1 }.keys
    return players.map { player ->
        val provider = provider(player)?.takeIf { player.name in repeated }
        if (provider == null) player.name else "${player.name} ($provider)"
    }
}

// What provides a player, by the name it goes by, so that the same speaker in two integrations can be told apart.
private fun provider(player: PlayerUiState): String? {
    val integration = player.integration.ifEmpty { return null }
    return providers[integration] ?: integration.split('_').joinToString(" ") { it.replaceFirstChar(Char::uppercase) }
}

private val providers =
    mapOf(
        "androidtv" to "Android TV",
        "androidtv_remote" to "Android TV",
        "apple_tv" to "Apple TV",
        "bang_olufsen" to "Bang & Olufsen",
        "bluesound" to "Bluesound",
        "braviatv" to "Sony Bravia",
        "cast" to "Google Cast",
        "denonavr" to "Denon AVR",
        "dlna_dmr" to "DLNA",
        "heos" to "HEOS",
        "linkplay" to "LinkPlay",
        "music_assistant" to "Music Assistant",
        "philips_js" to "Philips TV",
        "samsungtv" to "Samsung TV",
        "sonos" to "Sonos",
        "spotify" to "Spotify",
        "squeezebox" to "Squeezebox",
        "webostv" to "LG webOS",
        "yamaha_musiccast" to "MusicCast",
    )
