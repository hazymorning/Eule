package io.github.hazymorning.zuhause.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.integerResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsSection
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * What the app sends and keeps, on a page of its own from Settings, under the promise it keeps: no account, no ads, no
 * tracking. First whom it talks to, the user's own server and, for its updates, GitHub; then what stays on the phone,
 * and whether a backup of the phone takes it along; last what signing out and uninstalling delete. Where it [closes],
 * a pull down goes back from the page.
 */
@Composable
fun PrivacyScreen(contentPadding: PaddingValues, modifier: Modifier = Modifier, closes: Boolean = false) {
    TitledList(
        title = stringResource(R.string.settings_privacy),
        subtitle = stringResource(R.string.privacy_promise),
        contentPadding = contentPadding,
        modifier = modifier,
        closes = closes,
    ) {
        item {
            SettingsSection(title = stringResource(R.string.privacy_connections)) {
                SettingsGroup(rows = connectionRows())
            }
        }
        item {
            SettingsSection(title = stringResource(R.string.privacy_phone)) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.related)) {
                    SettingsGroup(rows = phoneRows())
                    Text(
                        text = stringResource(R.string.privacy_deleting),
                        style = Zuhause.type.label,
                        colour = Zuhause.colours.textSecondary,
                    )
                }
            }
        }
    }
}

// The user's own server, where everything the app shows comes from, and GitHub, asked for updates.
@Composable
private fun connectionRows(): List<@Composable () -> Unit> {
    val app = stringResource(R.string.app_name)
    val hours = integerResource(R.integer.update_check_interval_hours)
    val check = stringResource(R.string.settings_check)
    val updates = pluralStringResource(R.plurals.privacy_updates_detail, hours, hours, app, check)
    return listOf(
        { Fact(R.string.privacy_server, stringResource(R.string.privacy_server_detail, app)) },
        { Fact(R.string.privacy_updates, updates) },
    )
}

// The sign-in, the layout with the use that orders it, what the app last saw of the home, and the user's own photos.
private fun phoneRows(): List<@Composable () -> Unit> =
    listOf(
        { Fact(R.string.privacy_sign_in, stringResource(R.string.privacy_sign_in_detail)) },
        { Fact(R.string.privacy_layout, stringResource(R.string.privacy_layout_detail)) },
        { Fact(R.string.privacy_last, stringResource(R.string.privacy_last_detail)) },
        { Fact(R.string.privacy_photos, stringResource(R.string.privacy_photos_detail)) },
    )

// One thing the app does with the user's data: what it concerns, over what happens to it.
@Composable
private fun Fact(@StringRes title: Int, detail: String) {
    ListRow(title = stringResource(title), detail = detail)
}
