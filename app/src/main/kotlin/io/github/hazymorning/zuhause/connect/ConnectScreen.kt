package io.github.hazymorning.zuhause.connect

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.control.TextField
import io.github.hazymorning.zuhause.design.control.TextLink
import io.github.hazymorning.zuhause.design.control.WideButton
import io.github.hazymorning.zuhause.design.navigation.SectionHeader
import io.github.hazymorning.zuhause.design.settings.ListRow
import io.github.hazymorning.zuhause.design.settings.RowMark
import io.github.hazymorning.zuhause.design.settings.SettingsGroup
import io.github.hazymorning.zuhause.design.theme.Sizes
import io.github.hazymorning.zuhause.design.theme.Spacing
import io.github.hazymorning.zuhause.design.theme.Text
import io.github.hazymorning.zuhause.design.theme.Zuhause
import io.github.hazymorning.zuhause.haclient.RedirectMatch
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignInError
import io.github.hazymorning.zuhause.haclient.SignInRequest
import kotlinx.coroutines.delay
import io.github.hazymorning.zuhause.design.R as DesignR

/**
 * The first screen without a sign-in, on the canvas: servers on the network, an address, Home Assistant's page, the
 * first load. [onLeave] leaves the sign-in page with the error to show and whether the web view is missing.
 */
@Composable
fun ConnectScreen(
    state: ConnectUiState,
    onAskLocalNetwork: () -> Unit,
    onShow: (ConnectStep) -> Unit,
    onChoose: (Server) -> Unit,
    onEnter: (String) -> Unit,
    onSignIn: (RedirectMatch) -> Unit,
    onLeave: (SignInError?, Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val request = state.request
    val canvas = modifier.fillMaxSize().background(Zuhause.colours.bg)
    if (state.step == ConnectStep.SignIn && request != null) {
        SignInStep(state = state, request = request, onSignIn = onSignIn, onLeave = onLeave, modifier = canvas)
        return
    }
    Blocks(state = state, modifier = canvas) {
        when (state.step) {
            ConnectStep.Discovery -> {
                DiscoveryBlock(
                    state = state,
                    onAskLocalNetwork = onAskLocalNetwork,
                    onShow = onShow,
                    onChoose = onChoose,
                )
            }

            ConnectStep.Address, ConnectStep.SignIn -> {
                AddressBlock(state = state, onShow = onShow, onEnter = onEnter)
            }

            ConnectStep.FirstLoad -> {
                FirstLoadBlock(state)
            }
        }
    }
}

// The greeting under the status bar, the step at the bottom; one scrolling column when they meet.
@Composable
private fun Blocks(state: ConnectUiState, modifier: Modifier, content: @Composable () -> Unit) {
    val colours = Zuhause.colours
    BoxWithConstraints(modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = Spacing.page, vertical = Spacing.section),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
                Image(
                    painter = painterResource(DesignR.drawable.brand_mark),
                    contentDescription = null,
                    modifier = Modifier.padding(bottom = Spacing.section).size(Sizes.mark),
                )
                Text(
                    text = state.title ?: stringResource(R.string.app_name),
                    style = Zuhause.type.display,
                    colour = colours.textPrimary,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    text = stringResource(R.string.connect_tagline),
                    style = Zuhause.type.body,
                    colour = colours.textSecondary,
                )
            }
            Column(
                modifier = Modifier.padding(top = Spacing.section),
                verticalArrangement = Arrangement.spacedBy(Spacing.grid),
            ) { content() }
        }
    }
}

@Composable
private fun DiscoveryBlock(
    state: ConnectUiState,
    onAskLocalNetwork: () -> Unit,
    onShow: (ConnectStep) -> Unit,
    onChoose: (Server) -> Unit,
) {
    var isWaitOver by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(Timing.discoveryWait)
        isWaitOver = true
    }
    val enterAddress = { onShow(ConnectStep.Address) }
    when {
        state.discovery == ConnectDiscovery.NeedsPermission -> {
            WideButton(text = stringResource(R.string.connect_search), onTap = onAskLocalNetwork)
            EnterAddress(onTap = enterAddress, isQuiet = true)
        }

        state.discovery == ConnectDiscovery.Found -> {
            Found(state = state, onChoose = onChoose)
            EnterAddress(onTap = enterAddress, isQuiet = true)
        }

        state.discovery == ConnectDiscovery.NoNetwork -> {
            Said(
                title = stringResource(R.string.connect_no_network),
                body = stringResource(R.string.connect_no_network_body),
            )
            EnterAddress(onTap = enterAddress, isQuiet = false)
        }

        isWaitOver -> {
            Said(title = stringResource(R.string.connect_found_none), body = null)
            EnterAddress(onTap = enterAddress, isQuiet = false)
        }

        else -> {
            val looking = stringResource(R.string.connect_looking)
            SettingsGroup(rows = listOf { ListRow(title = looking, mark = RowMark.Pending) })
            EnterAddress(onTap = enterAddress, isQuiet = true)
        }
    }
}

// A heading and what it means, over the step's buttons.
@Composable
private fun Said(title: String, body: String?) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s)) {
        Text(text = title, style = Zuhause.type.title, colour = Zuhause.colours.textPrimary)
        if (body != null) Text(text = body, style = Zuhause.type.body, colour = Zuhause.colours.textSecondary)
    }
}

// The servers found, the first chosen, and the main button naming the chosen home.
@Composable
private fun Found(state: ConnectUiState, onChoose: (Server) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val chosen = selected.coerceAtMost(state.servers.lastIndex)
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(title = stringResource(R.string.connect_found))
        SettingsGroup(
            rows =
            state.servers.mapIndexed { index, server ->
                @Composable {
                    ListRow(
                        title = server.homeName,
                        detail = server.shownAddress,
                        mark = if (index == chosen) RowMark.Selected else RowMark.Unselected,
                        onTap = { selected = index },
                    )
                }
            },
        )
    }
    if (state.isSignInAgain) {
        Text(
            text = stringResource(R.string.connect_sign_in_again),
            style = Zuhause.type.body,
            colour = Zuhause.colours.textPrimary,
        )
    }
    state.error?.let { Text(text = stringResource(it), style = Zuhause.type.label, colour = Zuhause.colours.warning) }
    val server = state.servers[chosen]
    WideButton(
        text = stringResource(R.string.connect_to_home, server.homeName),
        onTap = { onChoose(server) },
        isPending = state.isPending,
    )
}

@Composable
private fun EnterAddress(onTap: () -> Unit, isQuiet: Boolean) {
    WideButton(
        text = stringResource(R.string.connect_enter_address),
        onTap = onTap,
        isQuiet = isQuiet,
        modifier = Modifier.testTag(TestTags.CONNECT_ENTER_ADDRESS),
    )
}

@Composable
private fun AddressBlock(state: ConnectUiState, onShow: (ConnectStep) -> Unit, onEnter: (String) -> Unit) {
    val text = rememberTextFieldState()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.sectionTitle)) {
        SectionHeader(title = stringResource(R.string.connect_address))
        TextField(
            state = text,
            placeholder = stringResource(R.string.connect_address_placeholder),
            error = state.error?.let { stringResource(it) },
            keyboardOptions = addressKeyboard,
            onImeAction = { onEnter(text.text.toString()) },
            isFocusedFirst = true,
            modifier = Modifier.testTag(TestTags.CONNECT_ADDRESS),
        )
    }
    if (state.isLocalNetworkDenied) {
        Text(
            text = stringResource(R.string.connect_local_network_reason),
            style = Zuhause.type.label,
            colour = Zuhause.colours.textSecondary,
        )
    }
    WideButton(
        text = stringResource(R.string.connect_connect),
        onTap = { onEnter(text.text.toString()) },
        isPending = state.isPending,
        modifier = Modifier.testTag(TestTags.CONNECT),
    )
    if (state.canDiscover) {
        WideButton(
            text = stringResource(R.string.connect_back_to_search),
            onTap = { onShow(ConnectStep.Discovery) },
            isQuiet = true,
        )
    }
}

@Composable
private fun FirstLoadBlock(state: ConnectUiState) {
    SettingsGroup(
        rows =
        FIRST_LOAD_STEPS.mapIndexed { index, step ->
            @Composable {
                val mark =
                    when {
                        index < state.firstLoadDone -> RowMark.Done
                        index == state.firstLoadDone -> RowMark.Pending
                        else -> RowMark.None
                    }
                ListRow(title = stringResource(step), mark = mark)
            }
        },
    )
}

// Home Assistant's page under a line that names the home and lets the user leave.
@Composable
private fun SignInStep(
    state: ConnectUiState,
    request: SignInRequest,
    onSignIn: (RedirectMatch) -> Unit,
    onLeave: (SignInError?, Boolean) -> Unit,
    modifier: Modifier,
) {
    val colours = Zuhause.colours
    Column(modifier.windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = Spacing.page, vertical = Spacing.m),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.grid),
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.connect_sign_in_heading, state.signInName),
                    style = Zuhause.type.title,
                    colour = colours.textPrimary,
                )
                if (!request.origin.isHttps) {
                    Text(
                        text = stringResource(R.string.connect_cleartext),
                        style = Zuhause.type.label,
                        colour = colours.textSecondary,
                    )
                }
            }
            TextLink(text = stringResource(DesignR.string.control_cancel), onTap = { onLeave(null, false) })
        }
        ConnectSignIn(
            request = request,
            onMatch = onSignIn,
            onFailed = { onLeave(SignInError.PageFailed, false) },
            onMissing = { onLeave(null, true) },
            onLeave = { onLeave(null, false) },
            modifier = Modifier.fillMaxWidth().weight(1f),
        )
    }
}

// The address a server row shows under its name: the one it is reached at on this network, else outside it.
private val Server.shownAddress: String
    get() = (internalAddress ?: externalAddresses.firstOrNull())?.origin.orEmpty()

private val addressKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go)
