package io.github.hazymorning.balm.ui.settings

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
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ha.ConnectionStatus
import io.github.hazymorning.balm.ha.LocalAddress
import io.github.hazymorning.balm.ha.normalizeServerUrl
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.DiscardDialog
import io.github.hazymorning.balm.ui.Field
import io.github.hazymorning.balm.ui.Header
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.QuietButton
import io.github.hazymorning.balm.ui.Route
import io.github.hazymorning.balm.ui.SaveBar
import io.github.hazymorning.balm.ui.SectionTitle
import io.github.hazymorning.balm.ui.Snackbars
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** The server: how the app reaches it, and the way out to log out or switch to another one. */
@Composable
fun ConnectionScreen(graph: AppGraph, onBack: () -> Unit, onNavigate: (Route) -> Unit) {
    val resources = LocalResources.current
    val palette = BalmTheme.palette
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
                it?.copy(url = main, internalUrl = local?.toString(), externalUrl = outside?.toString(), addressesSet = true)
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
                    ListRow(
                        title = statusText(status),
                        subtitle = stringResource(R.string.connection_status_hint),
                        icon = Icons.Link,
                        trailing = {
                            if (status is ConnectionStatus.LoginRequired) {
                                QuietButton(stringResource(R.string.connection_sign_in_again), { onNavigate(Route.Login()) })
                            } else {
                                QuietButton(stringResource(R.string.connection_retry), graph::connectNow)
                            }
                        },
                    )
                }

                SectionTitle(stringResource(R.string.connection_addresses))
                Column(Modifier.padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
                    Text(stringResource(R.string.connection_addresses_hint), style = MaterialTheme.typography.bodyMedium, color = palette.inkMuted)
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
                        fieldModifier = Modifier.testTag("internal-url"),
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
                        fieldModifier = Modifier.testTag("external-url"),
                    )
                }

                SectionTitle(stringResource(R.string.connection_account))
                Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                    ListRow(
                        title = stringResource(R.string.connection_sign_in_again),
                        subtitle = stringResource(R.string.connection_sign_in_again_hint),
                        icon = Icons.Refresh,
                        onClick = { onNavigate(Route.Login()) },
                    )
                    ListRow(
                        title = stringResource(R.string.connection_logout),
                        subtitle = stringResource(R.string.connection_logout_hint),
                        icon = Icons.Logout,
                        onClick = { confirmLogout = true },
                        modifier = Modifier.testTag("logout"),
                    )
                }
            }
            Snackbars(snackbars, Modifier.align(Alignment.BottomCenter).then(if (changed) Modifier else Modifier.navigationBarsPadding()))
        }
        // Changed addresses apply only once saved, with the button at the screen's bottom.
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
