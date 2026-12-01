package io.github.hazymorning.zuhause.connect

import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.view.View
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebStorage
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import io.github.hazymorning.zuhause.haclient.Address
import io.github.hazymorning.zuhause.haclient.ParsedAddress
import io.github.hazymorning.zuhause.haclient.RedirectMatch
import io.github.hazymorning.zuhause.haclient.SignInRequest
import java.io.ByteArrayInputStream
import java.net.HttpURLConnection

/**
 * Home Assistant's own sign-in page for [request] (sign-in S5.4): only its origin loads, our redirect hands the code
 * to [onMatch], and any other link opens outside the app. While the request [SignInRequest.bindsToHome], the process
 * stays on the home network, so the page never goes out over mobile data.
 */
@Composable
fun ConnectSignIn(
    request: SignInRequest,
    onMatch: (RedirectMatch) -> Unit,
    onFailed: () -> Unit,
    onMissing: () -> Unit,
    onLeave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val match by rememberUpdatedState(onMatch)
    val failed by rememberUpdatedState(onFailed)
    var generation by remember { mutableIntStateOf(0) }
    var view by remember { mutableStateOf<WebView?>(null) }
    BackHandler { view?.takeIf { it.canGoBack() }?.goBack() ?: onLeave() }
    DisposableEffect(request) {
        val connectivity = context.getSystemService(ConnectivityManager::class.java)
        val routeId = request.routeId
        if (request.bindsToHome && routeId != null) {
            connectivity.bindProcessToNetwork(Network.fromNetworkHandle(routeId))
        }
        onDispose { connectivity.bindProcessToNetwork(null) }
    }
    key(request, generation) {
        AndroidView(
            factory = { viewContext ->
                val created = signInView(viewContext, onMissing)
                created?.webViewClient =
                    SignInClient(
                        request = request,
                        onMatch = { match(it) },
                        onFailed = { failed() },
                        onGone = { generation++ },
                    )
                created?.loadUrl(request.pageUri)
                view = created
                created ?: View(viewContext)
            },
            modifier = modifier,
            onRelease = { released -> (released as? WebView)?.let(::forget) },
        )
    }
}

// Null when the phone has no system web view: constructing one throws, of a type Android does not document.
@SuppressLint("SetJavaScriptEnabled") // The server's own sign-in page needs it; other origins are refused.
private fun signInView(context: Context, onMissing: () -> Unit): WebView? {
    val view =
        try {
            WebView(context)
        } catch (_: RuntimeException) {
            onMissing()
            return null
        }
    view.settings.apply {
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        safeBrowsingEnabled = false
    }
    return view
}

// What a sign-in leaves behind is cleared, as hygiene rather than a guarantee.
private fun forget(view: WebView) {
    CookieManager.getInstance().removeAllCookies(null)
    WebStorage.getInstance().deleteAllData()
    view.clearCache(true)
    view.destroy()
}

private class SignInClient(
    private val request: SignInRequest,
    private val onMatch: (RedirectMatch) -> Unit,
    private val onFailed: () -> Unit,
    private val onGone: () -> Unit,
) : WebViewClient() {
    override fun shouldOverrideUrlLoading(view: WebView, webRequest: WebResourceRequest): Boolean {
        val uri = webRequest.url
        val match = request.match(uri.toString())
        val isOwn = match == RedirectMatch.None && uri.isOf(request.origin)
        when {
            match != RedirectMatch.None -> onMatch(match)
            !isOwn -> open(view.context, uri)
        }
        return !isOwn
    }

    override fun shouldInterceptRequest(view: WebView, webRequest: WebResourceRequest): WebResourceResponse? =
        if (webRequest.url.isOf(request.origin)) {
            null
        } else {
            WebResourceResponse(
                "text/plain",
                "utf-8",
                HttpURLConnection.HTTP_FORBIDDEN,
                "Forbidden",
                emptyMap(),
                ByteArrayInputStream(ByteArray(0)),
            )
        }

    override fun onReceivedError(view: WebView, webRequest: WebResourceRequest, error: WebResourceError) {
        if (webRequest.isForMainFrame) onFailed()
    }

    override fun onRenderProcessGone(view: WebView, detail: RenderProcessGoneDetail): Boolean {
        onGone()
        return true
    }
}

private fun open(context: Context, uri: Uri) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: ActivityNotFoundException) {
        // No app opens this link; the sign-in page stays as it is.
    }
}

// The same scheme, host and port: an address read as the user would have typed it, with its scheme.
private fun Uri.isOf(origin: Address): Boolean =
    (Address.parse(toString()) as? ParsedAddress.Valid)?.run { probeOrder.singleOrNull() } == origin
