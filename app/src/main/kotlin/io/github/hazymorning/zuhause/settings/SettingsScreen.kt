package io.github.hazymorning.zuhause.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.backdrop.rememberBackdrop
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Sizes
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.component.AppText
import io.github.hazymorning.zuhause.design.component.CleartextLine
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.HomeBackdrop
import io.github.hazymorning.zuhause.design.component.QuietButton
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.Sheet
import io.github.hazymorning.zuhause.design.component.SignOutSheet
import io.github.hazymorning.zuhause.design.component.TopBar
import io.github.hazymorning.zuhause.design.component.ValueRow
import io.github.hazymorning.zuhause.design.palette.BackdropImage
import io.github.hazymorning.zuhause.update.UpdateState
import io.github.hazymorning.zuhause.design.R as DesignR

/**
 * Settings (screens 6), on Home's palette: the server and its connection, the version and the update, and sign-out
 * behind its sheet. There is nothing to set.
 */
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    update: UpdateState,
    onBack: () -> Unit,
    onSignOut: () -> Unit,
    actions: UpdateActions,
    modifier: Modifier = Modifier,
) {
    val backdrop = rememberBackdrop(state.backdrop)
    var isSigningOut by rememberSaveable { mutableStateOf(false) }
    AppTheme(backdrop = backdrop) {
        Box(modifier.fillMaxSize()) {
            if (backdrop is BackdropImage) HomeBackdrop(backdrop) else GeneratedBackdrop()
            val scroll = rememberScrollState()
            val isScrolled by remember { derivedStateOf { scroll.value > 0 } }
            Column(
                Modifier
                    .fillMaxSize()
                    .verticalScroll(scroll)
                    .padding(horizontal = Spacing.screenMargin),
            ) {
                Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
                Spacer(Modifier.height(Sizes.topBarHeight + Spacing.s2))
                AppText(
                    text = stringResource(R.string.settings_heading),
                    style = TextStyles.headingL,
                    colour = AppTheme.palette.onSurface,
                    modifier = Modifier.semantics { heading() },
                )
                Server(state, Modifier.padding(top = Spacing.sectionGap))
                UpdateSection(update = update, actions = actions, modifier = Modifier.padding(top = Spacing.sectionGap))
                QuietButton(
                    text = stringResource(DesignR.string.settings_sign_out),
                    onTap = { isSigningOut = true },
                    icon = DesignR.drawable.icon_sign_out,
                    isLarge = true,
                    modifier = Modifier.padding(top = Spacing.sectionGap).fillMaxWidth(),
                )
                Spacer(Modifier.height(Spacing.listBottom))
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
            TopBar(onBack = onBack, connection = state.notice, isFilled = isScrolled)
            if (isSigningOut) {
                Sheet(onDismiss = { isSigningOut = false }) {
                    SignOutSheet(
                        homeName = state.homeName,
                        onSignOut = {
                            isSigningOut = false
                            onSignOut()
                        },
                        onCancel = { isSigningOut = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun Server(state: SettingsUiState, modifier: Modifier) {
    SectionHeading(text = stringResource(R.string.settings_home_assistant), modifier = modifier)
    ValueRow(name = stringResource(R.string.settings_home), value = state.homeName)
    state.address?.let { address ->
        val where = if (state.isAtHome) R.string.settings_address_internal else R.string.settings_address_external
        ValueRow(
            name = stringResource(R.string.connect_address),
            value = stringResource(where, address),
            isAddress = true,
        )
    }
    ValueRow(
        name = stringResource(R.string.settings_connection),
        value = stringResource(connectionText(state.connection)),
    )
    if (state.isCleartext) CleartextLine(text = stringResource(R.string.connect_cleartext))
}

private fun connectionText(connection: SettingsConnection): Int =
    when (connection) {
        SettingsConnection.Connected -> R.string.connection_connected
        SettingsConnection.Starting -> R.string.connection_starting
        SettingsConnection.Reconnecting -> R.string.connection_reconnecting
        SettingsConnection.Unreachable -> R.string.connection_unreachable
        SettingsConnection.Offline -> R.string.connect_no_network
    }
