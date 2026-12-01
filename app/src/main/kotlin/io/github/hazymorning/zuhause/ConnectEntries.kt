package io.github.hazymorning.zuhause

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleStartEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.hazymorning.zuhause.connect.ConnectScreen
import io.github.hazymorning.zuhause.connect.connectUiState
import io.github.hazymorning.zuhause.haclient.Server

/**
 * Connect's entry: discovery runs while it is started, and the local network request goes to the platform. [server]
 * is the server whose sign-in Home Assistant ended.
 */
@Composable
fun ConnectEntry(app: App, server: Server?) {
    val connect = app.connect
    LifecycleStartEffect(connect) {
        connect.startDiscovery()
        onStopOrDispose { connect.stopDiscovery() }
    }
    val appState by app.state.collectAsStateWithLifecycle()
    val connectState by connect.state.collectAsStateWithLifecycle()
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            connect.allowLocalNetwork(isGranted)
        }
    ConnectScreen(
        state = connectUiState(appState, connectState, server),
        onSearch = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.CINNAMON_BUN) {
                permission.launch(Manifest.permission.ACCESS_LOCAL_NETWORK)
            }
        },
        onShow = connect::show,
        onChoose = connect::choose,
        onEnter = connect::enter,
        onSignIn = connect::signIn,
        onLeave = { error, isWebViewMissing -> connect.leave(error, isWebViewMissing) },
    )
}
