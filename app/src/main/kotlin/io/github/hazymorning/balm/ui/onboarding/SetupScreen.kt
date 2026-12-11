package io.github.hazymorning.balm.ui.onboarding

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import io.github.hazymorning.balm.AppGraph
import io.github.hazymorning.balm.R
import io.github.hazymorning.balm.Setup
import io.github.hazymorning.balm.ui.StateMessage
import io.github.hazymorning.balm.ui.theme.BalmTheme
import io.github.hazymorning.balm.ui.theme.Icons

/** Shown once, while the examples are made from the user's entities. */
@Composable
fun SetupScreen(graph: AppGraph, setup: Setup) {
    Surface(Modifier.fillMaxSize().testTag("setup"), color = BalmTheme.palette.canvas) {
        if (setup == Setup.Failed) {
            StateMessage(
                title = stringResource(R.string.setup_failed),
                message = stringResource(R.string.setup_failed_message),
                icon = Icons.Offline,
                action = stringResource(R.string.action_try_again) to graph::runSetup,
                secondary = stringResource(R.string.setup_skip) to graph::skipSetup,
            )
        } else {
            StateMessage(
                title = stringResource(R.string.setup_running),
                message = stringResource(R.string.setup_running_message),
                loading = true,
            )
        }
    }
}
