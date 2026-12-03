package io.github.hazymorning.zuhause.haclient

import io.github.hazymorning.zuhause.haclient.protocol.TokenJson
import io.github.hazymorning.zuhause.haclient.protocol.protocolJson
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject
import okhttp3.Call
import okhttp3.Callback
import okhttp3.ConnectionSpec
import okhttp3.FormBody
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import java.io.IOException
import javax.net.ssl.SSLException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds
import kotlin.time.toJavaDuration

/** The client for [address] on [route]: its sockets, its name lookup and its cleartext rule. */
internal fun OkHttpClient.routed(route: Route, address: Address, timeout: Duration): OkHttpClient =
    newBuilder()
        .socketFactory(route.socketFactory)
        .dns(RouteDns(route, isCleartext = !address.isHttps))
        .connectionSpecs(if (address.isHttps) listOf(ConnectionSpec.MODERN_TLS) else listOf(ConnectionSpec.CLEARTEXT))
        .connectTimeout(timeout.toJavaDuration())
        .readTimeout(timeout.toJavaDuration())
        .pingInterval(PING_INTERVAL.toJavaDuration())
        .webSocketCloseTimeout(timeout.toJavaDuration())
        .build()

/** The connect timeout: short at home and on a VPN, longer on mobile data. */
internal val Route.timeout: Duration get() = if (kind == RouteKind.Cellular) 10.seconds else 3.seconds

/** The address check: whether Home Assistant answers at [address]. */
internal suspend fun OkHttpClient.checkProviders(address: Address): CheckResult {
    val request = Request.Builder().url("${address.origin}/auth/providers").build()
    return try {
        newCall(request).await().let { response ->
            val body = response.text()
            when {
                response.code == OK && body.hasProviders() -> {
                    CheckResult.HomeAssistant(address)
                }

                response.code == BAD_REQUEST && "onboarding_required" in body -> {
                    CheckResult.Failed(
                        SignInError.NotSetUp,
                    )
                }

                else -> {
                    CheckResult.Failed(SignInError.NotHomeAssistant)
                }
            }
        }
    } catch (_: SSLException) {
        CheckResult.Failed(SignInError.CertificateNotTrusted)
    } catch (_: IOException) {
        CheckResult.Failed(SignInError.NotFound)
    }
}

/** The answer of `/auth/token`: the tokens on 200, otherwise the status, or null when nothing answered. */
internal data class TokenAnswer(val tokens: TokenJson?, val status: Int?)

internal suspend fun OkHttpClient.requestTokens(address: Address, form: Map<String, String>): TokenAnswer {
    val body = FormBody.Builder().apply { form.forEach { (key, value) -> add(name = key, value = value) } }.build()
    val request =
        Request
            .Builder()
            .url("${address.origin}/auth/token")
            .post(body)
            .build()
    return try {
        newCall(request).await().let { response ->
            val tokens =
                if (response.code == OK) protocolJson.decodeFromString<TokenJson>(response.text()) else null
            TokenAnswer(tokens, response.code)
        }
    } catch (_: IOException) {
        TokenAnswer(null, null)
    } catch (_: SerializationException) {
        TokenAnswer(null, null)
    }
}

/** Revokes a refresh token; true once the server has answered 200. */
internal suspend fun OkHttpClient.revoke(address: Address, refreshToken: String): Boolean {
    val body = FormBody.Builder().add(name = "token", value = refreshToken).build()
    val request =
        Request
            .Builder()
            .url("${address.origin}/auth/revoke")
            .post(body)
            .build()
    return try {
        newCall(request).await().code == OK
    } catch (_: IOException) {
        false
    }
}

/** An image the server serves at [path], or null when it cannot be fetched or the two make no URL. */
internal suspend fun OkHttpClient.image(address: Address, path: String, accessToken: String): ByteArray? {
    val url = "${address.origin}/${path.removePrefix("/")}".toHttpUrlOrNull() ?: return null
    val request =
        Request
            .Builder()
            .url(url)
            .header(name = "Authorization", value = "Bearer $accessToken")
            .build()
    return try {
        newCall(request).await().let { response -> if (response.code == OK) response.bytes else null }
    } catch (_: IOException) {
        null
    }
}

/**
 * Puts [jpeg] into the server's own image store, as Home Assistant's own picture fields do: its id, under which the
 * server serves it, or null when it was not taken.
 */
internal suspend fun OkHttpClient.upload(address: Address, jpeg: ByteArray, accessToken: String): String? {
    val url = "${address.origin}/api/image/upload".toHttpUrlOrNull() ?: return null
    val body =
        MultipartBody
            .Builder()
            .setType(MultipartBody.FORM)
            .addFormDataPart(name = "file", filename = "room.jpg", body = jpeg.toRequestBody(JPEG))
            .build()
    val request =
        Request
            .Builder()
            .url(url)
            .header(name = "Authorization", value = "Bearer $accessToken")
            .post(body)
            .build()
    return try {
        newCall(request).await().let { response ->
            if (response.code == OK) {
                (protocolJson.parseToJsonElement(response.text()).jsonObject["id"] as? JsonPrimitive)?.content
            } else {
                null
            }
        }
    } catch (_: IOException) {
        null
    } catch (_: SerializationException) {
        null
    } catch (_: IllegalArgumentException) {
        null
    }
}

private val JPEG = "image/jpeg".toMediaType()

private fun String.hasProviders(): Boolean =
    try {
        (protocolJson.parseToJsonElement(this).jsonObject["providers"] as? JsonArray)?.isNotEmpty() == true
    } catch (_: SerializationException) {
        false
    } catch (_: IllegalArgumentException) {
        false
    }

// Resumes with the whole answer, read on OkHttp's thread: a body streams from the socket, and a caller on the main
// thread must not read it there.
private suspend fun Call.await(): Answer =
    suspendCancellableCoroutine { continuation ->
        continuation.invokeOnCancellation { cancel() }
        enqueue(
            object : Callback {
                override fun onResponse(call: Call, response: Response) {
                    val answer =
                        try {
                            response.use { Answer(it.code, it.body.bytes()) }
                        } catch (e: IOException) {
                            continuation.resumeWithException(e)
                            return
                        }
                    continuation.resume(answer)
                }

                override fun onFailure(call: Call, e: IOException) = continuation.resumeWithException(e)
            },
        )
    }

private val PING_INTERVAL = 10.seconds
private const val OK = 200
private const val BAD_REQUEST = 400
