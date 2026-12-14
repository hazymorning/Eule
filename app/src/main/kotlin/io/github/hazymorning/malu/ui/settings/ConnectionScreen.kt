package io.github.hazymorning.malu.ui.settings

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.ha.ConnectionStatus
import io.github.hazymorning.malu.ha.LocalAddress
import io.github.hazymorning.malu.ha.normalizeServerUrl
import io.github.hazymorning.malu.ui.Card
import io.github.hazymorning.malu.ui.DiscardDialog
import io.github.hazymorning.malu.ui.Field
import io.github.hazymorning.malu.ui.Header
import io.github.hazymorning.malu.ui.ListRow
import io.github.hazymorning.malu.ui.QuietButton
import io.github.hazymorning.malu.ui.Route
import io.github.hazymorning.malu.ui.SaveBar
import io.github.hazymorning.malu.ui.SectionTitle
import io.github.hazymorning.malu.ui.Toasts
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ConnectionScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit) {
    val resources = LocalResources.current
    val scope = rememberCoroutineScope()
    val snackbars = remember { SnackbarHostState() }
    val server by graph.servers.server.collectAsStateWithLifecycle()
    val status by graph.connection.status.collectAsStateWithLifecycle()
    var internal by rememberSaveable { mutableStateOf(server?.internalUrl.orEmpty()) }
    var external by rememberSaveable { mutableStateOf(server?.externalUrl.orEmpty()) }
    var internalError by remember { mutableStateOf<String?>(null) }
    var externalError by remember { mutableStateOf<String?>(null) }
    var confirmLogout by rememberSaveable { mutableStateOf(false) }
    var leaving by remember { mutableStateOf(false) }
    val changed = internal.trim() != server?.internalUrl.orEmpty() || external.trim() != server?.externalUrl.orEmpty()
    var confirmDiscard by rememberSaveable { mutableStateOf(false) }
    val leave = { if (changed) confirmDiscard = true else onBack() }
    BackHandler(enabled = changed) { confirmDiscard = true }

    fun save() {
        scope.launch {
            val local = internal.trim().takeIf { it.isNotEmpty() }?.let(::normalizeServerUrl)
            val outside = external.trim().takeIf { it.isNotEmpty() }?.let(::normalizeServerUrl)
            internalError = when {
                internal.isBlank() && external.isBlank() -> resources.getString(R.string.address_required)
                internal.isNotBlank() && local == null -> resources.getString(R.string.address_invalid)
                local != null && !withContext(Dispatchers.IO) { LocalAddress.allowed(local) } ->
                    resources.getString(R.string.address_insecure)
                else -> null
            }
            externalError = when {
                external.isNotBlank() && outside == null -> resources.getString(R.string.address_invalid)
                outside != null && !outside.isHttps -> resources.getString(R.string.address_external_https)
                else -> null
            }
            if (internalError != null || externalError != null) return@launch
            // The address used to sign in becomes one of these two, so that every address is the user's choice.
            val main = (local ?: outside)?.toString() ?: return@launch
            graph.servers.update {
                it?.copy(
                    url = main,
                    internalUrl = local?.toString(),
                    externalUrl = outside?.toString(),
                    // The address that answered last may be one that was just taken away.
                    lastUrl = null,
                    addressesSet = true,
                )
            }
            internal = local?.toString().orEmpty()
            external = outside?.toString().orEmpty()
            graph.connectNow()
            snackbars.showSnackbar(resources.getString(R.string.addresses_saved))
        }
    }

    Column(Modifier.fillMaxSize().imePadding()) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Column(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState())
                    .then(if (changed) Modifier else Modifier.navigationBarsPadding())
                    .padding(bottom = Space.xxl),
            ) {
                Header(title = server?.name ?: stringResource(R.string.connection_title), subtitle = server?.url, onBack = leave)

                Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                    // Reconnecting happens by itself; the button is there for when waiting is not wanted.
                    ListRow(
                        title = statusText(status),
                        icon = Icons.Link,
                        trailing = when (status) {
                            is ConnectionStatus.Connected -> null
                            ConnectionStatus.LoginRequired -> {
                                { QuietButton(stringResource(R.string.connection_sign_in_again), { onNavigate(Route.Login()) }) }
                            }
                            else -> {
                                { QuietButton(stringResource(R.string.connection_retry), graph::connectNow) }
                            }
                        },
                    )
                }

                SectionTitle(stringResource(R.string.connection_addresses))
                Column(Modifier.padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
                    Field(
                        value = internal,
                        onValueChange = {
                            internal = it
                            internalError = null
                        },
                        label = stringResource(R.string.connection_internal),
                        placeholder = stringResource(R.string.connection_internal_placeholder),
                        error = internalError,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                    )
                    Field(
                        value = external,
                        onValueChange = {
                            external = it
                            externalError = null
                        },
                        label = stringResource(R.string.connection_external),
                        placeholder = stringResource(R.string.connection_external_placeholder),
                        error = externalError,
                        hint = stringResource(R.string.connection_external_hint),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, autoCorrectEnabled = false),
                    )
                }

                SectionTitle(stringResource(R.string.connection_account))
                Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                    ListRow(
                        title = stringResource(R.string.connection_sign_in_again),
                        icon = Icons.Refresh,
                        onClick = { onNavigate(Route.Login()) },
                    )
                    ListRow(
                        title = stringResource(R.string.connection_logout),
                        icon = Icons.Logout,
                        onClick = { confirmLogout = true },
                    )
                }
            }
            Toasts(snackbars, Modifier.align(Alignment.BottomCenter).then(if (changed) Modifier else Modifier.navigationBarsPadding()))
        }
        AnimatedVisibility(visible = changed, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
            SaveBar(dirty = true, onSave = ::save, modifier = Modifier.navigationBarsPadding(), label = stringResource(R.string.connection_save))
        }
    }

    if (confirmDiscard) {
        DiscardDialog(
            onDiscard = {
                confirmDiscard = false
                onBack()
            },
            onKeep = { confirmDiscard = false },
        )
    }

    if (confirmLogout) {
        AlertDialog(
            onDismissRequest = { if (!leaving) confirmLogout = false },
            title = { Text(stringResource(R.string.logout_title)) },
            text = { Text(stringResource(R.string.logout_message)) },
            confirmButton = {
                QuietButton(stringResource(R.string.connection_logout), enabled = !leaving, onClick = {
                    leaving = true
                    scope.launch { graph.signOut() }
                })
            },
            dismissButton = { QuietButton(stringResource(R.string.action_cancel), { confirmLogout = false }, enabled = !leaving) },
        )
    }
}
