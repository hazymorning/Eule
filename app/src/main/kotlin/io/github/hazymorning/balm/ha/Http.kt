package io.github.hazymorning.balm.ha

import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

fun httpClient(): OkHttpClient = OkHttpClient.Builder()
    .connectTimeout(6, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .pingInterval(15, TimeUnit.SECONDS)
    .build()

suspend fun Call.await(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onResponse(call: Call, response: Response) = continuation.resume(response) { _, _, _ -> response.close() }
        override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)
    })
}

/**
 * Turns what people type into the base URL of a server: `homeassistant.local` becomes
 * `http://homeassistant.local:8123/`, a URL with a scheme is taken as it is, minus any path.
 */
fun normalizeServerUrl(input: String): HttpUrl? {
    val text = input.trim().trimEnd('/')
    if (text.isEmpty() || text.any { it.isWhitespace() }) return null
    val hasScheme = text.contains("://")
    val parsed = (if (hasScheme) text else "http://$text").toHttpUrlOrNull() ?: return null
    if (parsed.scheme != "http" && parsed.scheme != "https") return null
    val explicitPort = Regex("^(?:[a-z]+://)?(?:\\[[^]]+]|[^/:]+):\\d+", RegexOption.IGNORE_CASE).containsMatchIn(text)
    val builder = parsed.newBuilder().encodedPath("/").query(null).fragment(null)
    if (!hasScheme && !explicitPort) builder.port(8123)
    return builder.build()
}
