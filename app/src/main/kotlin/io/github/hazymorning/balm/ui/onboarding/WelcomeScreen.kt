package io.github.hazymorning.balm.ui.onboarding

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.ui.Card
import io.github.hazymorning.balm.ui.Field
import io.github.hazymorning.balm.ui.ListRow
import io.github.hazymorning.balm.ui.PrimaryButton
import io.github.hazymorning.balm.ui.SectionTitle
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons
import io.github.hazymorning.balm.ui.theme.Space
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** The first screen: Home Assistant servers found nearby, or an address to type. */
@Composable
fun WelcomeScreen(graph: AppGraph, onServer: (String) -> Unit) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val palette = BalmTheme.palette
    val scope = rememberCoroutineScope()
    val discovery = remember { Discovery(context.applicationContext) }
    DisposableEffect(discovery) {
        discovery.start()
        onDispose { discovery.stop() }
    }
    val found by discovery.found.collectAsStateWithLifecycle()
    val failed by discovery.failed.collectAsStateWithLifecycle()
    var searchedLong by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(SEARCH_TIME)
        searchedLong = true
    }
    var address by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var checking by remember { mutableStateOf(false) }

    fun connect(input: String) {
        if (checking || input.isBlank()) return
        scope.launch {
            checking = true
            error = null
            when (val result = ServerCheck.check(graph.http, input)) {
                is ServerCheck.Result.Ok -> onServer(result.url.toString())
                is ServerCheck.Result.Failed -> error = when (result.problem) {
                    ServerCheck.Problem.INVALID -> resources.getString(R.string.address_invalid)
                    ServerCheck.Problem.INSECURE -> resources.getString(R.string.address_insecure)
                    ServerCheck.Problem.UNREACHABLE -> resources.getString(R.string.address_unreachable, result.host)
                    ServerCheck.Problem.NOT_HOME_ASSISTANT -> resources.getString(R.string.address_not_home_assistant, result.host)
                }
            }
            checking = false
        }
    }

    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .navigationBarsPadding()
            .padding(bottom = Space.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Spacer(Modifier.windowInsetsTopHeight(WindowInsets.statusBars))
        Column(Modifier.widthIn(max = 560.dp).fillMaxWidth()) {
            Spacer(Modifier.size(Space.xxxl))
            Image(
                painterResource(R.drawable.brand_mark),
                contentDescription = null,
                colorFilter = ColorFilter.tint(palette.accent),
                modifier = Modifier.padding(horizontal = Space.screen).size(64.dp),
            )
            Spacer(Modifier.size(Space.xl))
            Text(
                stringResource(R.string.welcome_title),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = Space.screen).semantics { heading() },
            )
            Spacer(Modifier.size(Space.m))
            Text(
                stringResource(R.string.welcome_message),
                style = MaterialTheme.typography.bodyLarge,
                color = palette.inkMuted,
                modifier = Modifier.padding(horizontal = Space.screen),
            )
            Spacer(Modifier.size(Space.xl))

            SectionTitle(stringResource(R.string.welcome_found))
            Card(Modifier.padding(horizontal = Space.l).fillMaxWidth()) {
                if (found.isEmpty()) {
                    val searching = !failed && !searchedLong
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = Space.xl, vertical = Space.l),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Space.l),
                    ) {
                        if (searching) {
                            CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                        } else {
                            Icon(Icons.Search, contentDescription = null, tint = palette.inkFaint)
                        }
                        Text(
                            stringResource(if (searching) R.string.welcome_searching else R.string.welcome_nothing_found),
                            style = MaterialTheme.typography.bodyLarge,
                            color = palette.inkMuted,
                        )
                    }
                } else {
                    found.forEach { server ->
                        ListRow(
                            title = server.name,
                            subtitle = server.url.removeSuffix("/"),
                            icon = Icons.Home,
                            onClick = { connect(server.url) },
                            trailing = { Icon(Icons.ChevronRight, contentDescription = null, tint = palette.inkFaint) },
                            modifier = Modifier.testTag("found-server"),
                        )
                    }
                }
            }

            SectionTitle(stringResource(R.string.welcome_address))
            Column(Modifier.padding(horizontal = Space.screen), verticalArrangement = Arrangement.spacedBy(Space.xl)) {
                Field(
                    value = address,
                    onValueChange = {
                        address = it
                        error = null
                    },
                    label = stringResource(R.string.address_label),
                    placeholder = stringResource(R.string.address_placeholder),
                    error = error,
                    hint = stringResource(R.string.address_hint),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Uri,
                        imeAction = ImeAction.Go,
                        autoCorrectEnabled = false,
                    ),
                    keyboardActions = KeyboardActions(onGo = { connect(address) }),
                    fieldModifier = Modifier.testTag("server-address"),
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Space.l)) {
                    PrimaryButton(
                        text = stringResource(R.string.address_continue),
                        onClick = { connect(address) },
                        enabled = address.isNotBlank() && !checking,
                        modifier = Modifier.testTag("connect"),
                    )
                    if (checking) {
                        CircularProgressIndicator(color = palette.accent, strokeWidth = 2.dp, modifier = Modifier.size(22.dp))
                        Text(stringResource(R.string.address_checking), color = palette.inkMuted)
                    }
                }
            }
        }
    }
}

private const val SEARCH_TIME = 8_000L
