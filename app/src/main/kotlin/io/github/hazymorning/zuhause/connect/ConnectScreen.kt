package io.github.hazymorning.zuhause.connect

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import io.github.hazymorning.zuhause.R
import io.github.hazymorning.zuhause.design.AppTheme
import io.github.hazymorning.zuhause.design.Spacing
import io.github.hazymorning.zuhause.design.TestTags
import io.github.hazymorning.zuhause.design.TextStyles
import io.github.hazymorning.zuhause.design.Timing
import io.github.hazymorning.zuhause.design.component.AppText
import io.github.hazymorning.zuhause.design.component.CleartextLine
import io.github.hazymorning.zuhause.design.component.ErrorLine
import io.github.hazymorning.zuhause.design.component.Field
import io.github.hazymorning.zuhause.design.component.FirstLoadStep
import io.github.hazymorning.zuhause.design.component.GeneratedBackdrop
import io.github.hazymorning.zuhause.design.component.MainButton
import io.github.hazymorning.zuhause.design.component.QuietButton
import io.github.hazymorning.zuhause.design.component.SectionHeading
import io.github.hazymorning.zuhause.design.component.ServerRow
import io.github.hazymorning.zuhause.design.palette.Backdrop
import io.github.hazymorning.zuhause.design.palette.Seed
import io.github.hazymorning.zuhause.haclient.RedirectMatch
import io.github.hazymorning.zuhause.haclient.Server
import io.github.hazymorning.zuhause.haclient.SignInError
import io.github.hazymorning.zuhause.haclient.SignInRequest
import kotlinx.coroutines.delay
import io.github.hazymorning.zuhause.design.R as DesignR

/**
 * The first screen without a sign-in (screens 7): servers on the network, an address, Home Assistant's page, the first
 * load. [onLeave] leaves the sign-in page with the error to show and whether the web view is missing.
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
    AppTheme(backdrop = Backdrop.Generated(Seed.Connect)) {
        GeneratedBackdrop()
        val request = state.request
        if (state.step == ConnectStep.SignIn && request != null) {
            SignInStep(state = state, request = request, onSignIn = onSignIn, onLeave = onLeave, modifier = modifier)
        } else {
            Blocks(state = state, modifier = modifier) {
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
    }
}

// The top block under the status bar, the bottom block at the bottom; one scrolling column when they meet.
@Composable
private fun Blocks(state: ConnectUiState, modifier: Modifier, content: @Composable () -> Unit) {
    val palette = AppTheme.palette
    BoxWithConstraints(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .heightIn(min = maxHeight)
                .padding(horizontal = Spacing.screenMargin),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(Modifier.padding(top = Spacing.s24)) {
                AppText(
                    text = state.title ?: stringResource(R.string.app_name),
                    style = TextStyles.headingL,
                    colour = palette.onSurface,
                )
                Spacer(Modifier.height(Spacing.s2))
                AppText(
                    text = stringResource(R.string.connect_tagline),
                    style = TextStyles.body,
                    colour = palette.onSurfaceMuted,
                )
            }
            Column(Modifier.padding(top = Spacing.s8, bottom = Spacing.s10)) { content() }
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
            EnterAddressLink(onTap = enterAddress)
        }

        state.discovery == ConnectDiscovery.Found -> {
            Found(state = state, onChoose = onChoose)
            EnterAddressLink(onTap = enterAddress)
        }

        state.discovery == ConnectDiscovery.NoNetwork -> {
            SectionHeading(text = stringResource(R.string.connect_no_network))
            AppText(
                text = stringResource(R.string.connect_no_network_body),
                style = TextStyles.body,
                colour = AppTheme.palette.onSurfaceMuted,
            )
            Spacer(Modifier.height(Spacing.s4))
            WideButton(text = stringResource(R.string.connect_enter_address), onTap = enterAddress, modifier = enterTag)
        }

        isWaitOver -> {
            SectionHeading(text = stringResource(R.string.connect_found_none))
            Spacer(Modifier.height(Spacing.s4))
            WideButton(text = stringResource(R.string.connect_enter_address), onTap = enterAddress, modifier = enterTag)
        }

        else -> {
            SectionHeading(text = stringResource(R.string.connect_looking), isPending = true)
            EnterAddressLink(onTap = enterAddress)
        }
    }
}

// The servers found, the first selected, and the main button naming the selected home.
@Composable
private fun Found(state: ConnectUiState, onChoose: (Server) -> Unit) {
    var selected by rememberSaveable { mutableIntStateOf(0) }
    val chosen = selected.coerceAtMost(state.servers.lastIndex)
    SectionHeading(text = stringResource(R.string.connect_found))
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        state.servers.forEachIndexed { index, server ->
            ServerRow(
                homeName = server.homeName,
                address = server.shownAddress,
                isSelected = index == chosen,
                onSelect = { selected = index },
            )
        }
    }
    if (state.isSignInAgain) {
        Spacer(Modifier.height(Spacing.s4))
        AppText(
            text = stringResource(R.string.connect_sign_in_again),
            style = TextStyles.body,
            colour = AppTheme.palette.onSurface,
        )
    }
    state.error?.let { ErrorLine(text = stringResource(it)) }
    Spacer(Modifier.height(Spacing.s4))
    val server = state.servers[chosen]
    MainButton(
        text = stringResource(R.string.connect_to_home, server.homeName),
        onTap = { onChoose(server) },
        isLarge = true,
        isPending = state.isPending,
        modifier = Modifier.fillMaxWidth(),
    )
    Spacer(Modifier.height(Spacing.s2))
}

@Composable
private fun WideButton(text: String, onTap: () -> Unit, modifier: Modifier = Modifier) {
    MainButton(text = text, onTap = onTap, isLarge = true, modifier = modifier.fillMaxWidth())
}

@Composable
private fun EnterAddressLink(onTap: () -> Unit) {
    QuietButton(
        text = stringResource(R.string.connect_enter_address),
        onTap = onTap,
        fill = false,
        modifier = enterTag.fillMaxWidth(),
    )
}

@Composable
private fun AddressBlock(state: ConnectUiState, onShow: (ConnectStep) -> Unit, onEnter: (String) -> Unit) {
    val palette = AppTheme.palette
    val text = rememberTextFieldState()
    SectionHeading(text = stringResource(R.string.connect_address))
    Field(
        state = text,
        placeholder = stringResource(R.string.connect_address_placeholder),
        error = state.error?.let { stringResource(it) },
        keyboardOptions = addressKeyboard,
        modifier = Modifier.testTag(TestTags.CONNECT_ADDRESS),
        onImeAction = { onEnter(text.text.toString()) },
        isFocusedFirst = true,
        isAddress = true,
    )
    if (state.isLocalNetworkDenied) {
        Spacer(Modifier.height(Spacing.s2))
        AppText(
            text = stringResource(R.string.connect_local_network_reason),
            style = TextStyles.support,
            colour = palette.onSurfaceMuted,
        )
    }
    Spacer(Modifier.height(Spacing.s4))
    MainButton(
        text = stringResource(R.string.connect_connect),
        onTap = { onEnter(text.text.toString()) },
        isLarge = true,
        isPending = state.isPending,
        modifier = Modifier.testTag(TestTags.CONNECT).fillMaxWidth(),
    )
    if (state.canDiscover) {
        QuietButton(
            text = stringResource(R.string.connect_back_to_search),
            onTap = { onShow(ConnectStep.Discovery) },
            fill = false,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun FirstLoadBlock(state: ConnectUiState) {
    FIRST_LOAD_STEPS.forEachIndexed { index, text ->
        FirstLoadStep(
            text = stringResource(text),
            isDone = index < state.firstLoadDone,
            isCurrent = index == state.firstLoadDone,
        )
    }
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
    val palette = AppTheme.palette
    Column(modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(start = Spacing.screenMargin, top = Spacing.s2, bottom = Spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                AppText(
                    text = stringResource(R.string.connect_sign_in_heading, state.signInName),
                    style = TextStyles.headingS,
                    colour = palette.onSurface,
                )
                if (!request.origin.isHttps) CleartextLine(text = stringResource(R.string.connect_cleartext))
            }
            QuietButton(
                text = stringResource(DesignR.string.app_cancel),
                onTap = { onLeave(null, false) },
                fill = false,
            )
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

private val enterTag = Modifier.testTag(TestTags.CONNECT_ENTER_ADDRESS)

private val addressKeyboard =
    KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go)
