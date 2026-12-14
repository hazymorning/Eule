package io.github.hazymorning.malu.ui.onboarding

import android.annotation.SuppressLint
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.view.ViewGroup
import android.webkit.ConsoleMessage
import android.webkit.JsPromptResult
import android.webkit.JsResult
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.viewinterop.AndroidView
import io.github.hazymorning.malu.AppGraph
import io.github.hazymorning.malu.R
import io.github.hazymorning.malu.design.Spacing
import io.github.hazymorning.malu.ha.AuthRejectedException
import io.github.hazymorning.malu.ui.PageHeader
import io.github.hazymorning.malu.ui.StateMessage
import io.github.hazymorning.malu.ui.theme.Icons
import io.github.hazymorning.malu.ui.theme.MaluTheme
import java.io.ByteArrayInputStream
import java.util.UUID
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

private enum class LoginPhase { LOADING, SHOWN, SIGNING_IN, PAGE_FAILED, REJECTED, FAILED }

/**
 * Home Assistant's own login page; the app only catches the redirect at its end. Without [url] it signs in again
 * through the first of the server's addresses that answers now: away from home that is rarely the one of the first login.
 */
@Composable
fun LoginScreen(graph: AppGraph, url: String?, onBack: () -> Unit, onSignedIn: () -> Unit) {
    var base by remember(url) { mutableStateOf(url?.toHttpUrlOrNull()) }
    val state = rememberSaveable { UUID.randomUUID().toString() }
    var phase by remember { mutableStateOf(LoginPhase.LOADING) }
    var attempt by remember { mutableIntStateOf(0) }
    if (url == null) {
        LaunchedEffect(attempt) {
            base = null
            base = graph.candidates(again = true).firstNotNullOfOrNull { address ->
                (ServerCheck.check(graph.http, address.toString()) as? ServerCheck.Result.Ok)?.url
            }
            if (base == null) phase = LoginPhase.PAGE_FAILED
        }
    }
    val scope = rememberCoroutineScope()
    val signedIn by rememberUpdatedState(onSignedIn)
    val palette = MaluTheme.palette

    fun finish(result: Result<String>) {
        val address = base ?: return
        if (phase == LoginPhase.SIGNING_IN) return
        val code = result.getOrElse {
            phase = LoginPhase.REJECTED
            return
        }
        phase = LoginPhase.SIGNING_IN
        scope.launch {
            phase = try {
                graph.signIn(address, code)
                WebStorage.getInstance().deleteOrigin(address.newBuilder().encodedPath("/").build().toString().removeSuffix("/"))
                signedIn()
                LoginPhase.SIGNING_IN
            } catch (e: CancellationException) {
                throw e
            } catch (e: AuthRejectedException) {
                LoginPhase.REJECTED
            } catch (e: Exception) {
                LoginPhase.FAILED
            }
        }
    }

    val address = base
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.section)) {
        PageHeader(
            title = stringResource(R.string.login_title),
            hint = address?.host?.let { stringResource(R.string.login_subtitle, it) },
            onBack = onBack,
            modifier = Modifier.statusBarsPadding().padding(horizontal = Spacing.edge),
        )
        Box(Modifier.fillMaxWidth().weight(1f).imePadding().navigationBarsPadding()) {
            if (address != null && phase != LoginPhase.PAGE_FAILED) {
                LoginPage(
                    attempt = attempt,
                    start = graph.auth.authorizeUrl(address, state).toString(),
                    host = address.host,
                    onRedirect = { redirect -> graph.auth.codeFromRedirect(redirect, state) },
                    onResult = ::finish,
                    onShown = { if (phase == LoginPhase.LOADING) phase = LoginPhase.SHOWN },
                    onFailed = { if (phase == LoginPhase.LOADING || phase == LoginPhase.SHOWN) phase = LoginPhase.PAGE_FAILED },
                )
            }
            when (phase) {
                LoginPhase.LOADING -> LinearProgressIndicator(
                    color = palette.accent,
                    trackColor = palette.sunken,
                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                )
                LoginPhase.SHOWN -> Unit
                LoginPhase.SIGNING_IN -> Surface(Modifier.fillMaxSize(), color = palette.canvas) {
                    StateMessage(
                        title = stringResource(R.string.login_signing_in),
                        message = stringResource(R.string.login_signing_in_message),
                        loading = true,
                    )
                }
                else -> Surface(Modifier.fillMaxSize(), color = palette.canvas) {
                    val (title, message) = when (phase) {
                        LoginPhase.PAGE_FAILED -> R.string.login_page_failed to R.string.login_page_failed_message
                        LoginPhase.REJECTED -> R.string.login_rejected to R.string.login_rejected_message
                        else -> R.string.login_failed to R.string.login_failed_message
                    }
                    StateMessage(
                        title = stringResource(title),
                        message = stringResource(message),
                        icon = Icons.Warning,
                        action = stringResource(R.string.action_try_again) to {
                            phase = LoginPhase.LOADING
                            attempt += 1
                        },
                        secondary = stringResource(R.string.action_back) to onBack,
                    )
                }
            }
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun LoginPage(
    attempt: Int,
    start: String,
    host: String,
    onRedirect: (String) -> Result<String>?,
    onResult: (Result<String>) -> Unit,
    onShown: () -> Unit,
    onFailed: () -> Unit,
) {
    val redirect by rememberUpdatedState(onRedirect)
    val result by rememberUpdatedState(onResult)
    val shown by rememberUpdatedState(onShown)
    val failed by rememberUpdatedState(onFailed)
    key(attempt) {
        AndroidView(
            factory = { context ->
                WebView(context).apply {
                    layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                    settings.javaScriptEnabled = true
                    settings.domStorageEnabled = true
                    settings.allowFileAccess = false
                    settings.allowContentAccess = false
                    settings.textZoom = (context.resources.configuration.fontScale * 100).roundToInt()
                    // What the login page writes to its console may name the user or the server: outside a debug build
                    // it stays out of the log.
                    val debuggable = context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE != 0
                    webChromeClient = object : WebChromeClient() {
                        override fun onConsoleMessage(message: ConsoleMessage): Boolean = !debuggable

                        // As without a WebChromeClient: the page's dialogs never show, so none can pose as the app's.
                        override fun onJsAlert(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
                            result.cancel()
                            return true
                        }

                        override fun onJsConfirm(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
                            result.cancel()
                            return true
                        }

                        override fun onJsPrompt(
                            view: WebView,
                            url: String?,
                            message: String?,
                            defaultValue: String?,
                            result: JsPromptResult,
                        ): Boolean {
                            result.cancel()
                            return true
                        }

                        override fun onJsBeforeUnload(view: WebView, url: String?, message: String?, result: JsResult): Boolean {
                            result.confirm()
                            return true
                        }
                    }
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                            val target = request.url.toString()
                            redirect(target)?.let {
                                result(it)
                                return true
                            }
                            if (request.isForMainFrame && request.url.host != host) {
                                // A link off the server opens in the browser, and only on a tap: the login page cannot
                                // start other apps by itself.
                                if (request.hasGesture() && request.url.scheme in setOf("http", "https", "mailto")) {
                                    try {
                                        view.context.startActivity(
                                            Intent(Intent.ACTION_VIEW, request.url).addCategory(Intent.CATEGORY_BROWSABLE),
                                        )
                                    } catch (e: RuntimeException) {
                                        // Nothing can open it, or may; the login page stays.
                                    }
                                }
                                return true
                            }
                            return false
                        }

                        // A redirect that skips the hook above still never reaches the network.
                        override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? {
                            val caught = redirect(request.url.toString()) ?: return null
                            view.post { result(caught) }
                            return WebResourceResponse("text/plain", "utf-8", 204, "No Content", emptyMap(), ByteArrayInputStream(ByteArray(0)))
                        }

                        override fun onPageFinished(view: WebView, url: String?) {
                            shown()
                        }

                        override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                            if (request.isForMainFrame) failed()
                        }

                        // The failed state drops this WebView, which is unusable once its renderer is gone.
                        override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
                            failed()
                            return true
                        }
                    }
                    loadUrl(start)
                }
            },
            onRelease = { it.destroy() },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
