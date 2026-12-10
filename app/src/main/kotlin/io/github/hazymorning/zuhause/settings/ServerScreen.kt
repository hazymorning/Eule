package io.github.hazymorning.zuhause.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.design.navigation.TitledList
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.settings.SettingsRow
import io.github.hazymorning.zuhause.design.settings.WarningButton
import io.github.hazymorning.zuhause.design.sheet.Sheet
import io.github.hazymorning.zuhause.design.sheet.SheetAction
import io.github.hazymorning.zuhause.design.sheet.SheetFoot
import io.github.hazymorning.zuhause.design.sheet.SheetMessage
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause

/**
 * The home and its server, on a page of its own from Settings, under the home's name: how it is connected and at which
 * address, with a note under them while the connection is unencrypted; and, apart, signing out, behind a confirmation
 * that says what the phone forgets. Where it [closes], a pull down goes back from the page.
 */
@Composable
fun ServerScreen(
    state: SettingsUiState,
    onSignOut: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    closes: Boolean = false,
) {
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    TitledList(title = state.homeName, contentPadding = contentPadding, modifier = modifier, closes = closes) {
        item {
            Column(
                modifier = Modifier.padding(horizontal = Spacing.page),
                verticalArrangement = Arrangement.spacedBy(Spacing.related),
            ) {
                SettingsGroup(rows = serverRows(state))
                if (state.isCleartext) {
                    Text(
                        text = stringResource(R.string.connect_cleartext),
                        style = Zuhause.type.label,
                        colour = Zuhause.colours.textSecondary,
                    )
                }
            }
        }
        item {
            WarningButton(
                text = stringResource(R.string.sign_out),
                onTap = { isSigningOut = true },
                modifier = Modifier.padding(horizontal = Spacing.page),
            )
        }
    }
    if (isSigningOut) {
        Sheet(
            title = stringResource(R.string.sign_out_title, state.homeName),
            glyph = Glyph.Home,
            onDismiss = { isSigningOut = false },
            foot = SheetFoot.Answers(listOf(SheetAction(text = stringResource(R.string.sign_out), onTap = onSignOut))),
        ) {
            SheetMessage(stringResource(R.string.sign_out_body))
        }
    }
}

// How the home is connected, and the address in use once there is one.
@Composable
private fun serverRows(state: SettingsUiState): List<@Composable () -> Unit> {
    val connection = stringResource(connectionText(state.connection, state.isAtHome))
    return listOfNotNull(
        { SettingsRow(label = stringResource(R.string.settings_connection), value = connection) },
        state.address?.let { address -> { SettingsRow(label = stringResource(R.string.settings_address), value = address) } },
    )
}
