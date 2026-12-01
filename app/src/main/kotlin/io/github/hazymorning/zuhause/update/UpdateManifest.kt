package io.github.hazymorning.zuhause.update

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.net.HttpURLConnection

/** The update manifest, `update.json` beside every release APK; [apk] is resolved against the manifest's address. */
@Serializable
internal data class UpdateManifest(
    val versionCode: Long,
    val versionName: String,
    val apk: String,
    val size: Long,
    val sha256: String,
)

private val json = Json { ignoreUnknownKeys = true }

private val sha256Form = Regex("[0-9a-f]{64}")

/**
 * Reads the manifest at [address] with [client]; null when there is no release yet (404). Anything else that is
 * not a manifest of at most [maxBytes] bytes, whose APK is at most [apkMaxBytes] bytes and is fetched with the
 * address's scheme, throws [IOException]: the address is unreachable as far as the update is concerned.
 */
internal fun fetchManifest(
    client: OkHttpClient,
    address: HttpUrl,
    maxBytes: Long,
    apkMaxBytes: Long,
): UpdateManifest? =
    client.newCall(Request(address)).execute().use { response ->
        if (response.code == HttpURLConnection.HTTP_NOT_FOUND) return null
        if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
        // Counted while reading: Content-Length is what the server claims.
        val text = response.body.source().use { if (it.request(maxBytes + 1)) null else it.readUtf8() }
        text?.let { manifestOf(it, response.request.url, apkMaxBytes) } ?: throw IOException("Not an update manifest")
    }

private fun manifestOf(text: String, url: HttpUrl, apkMaxBytes: Long): UpdateManifest? {
    val manifest =
        try {
            json.decodeFromString<UpdateManifest>(text)
        } catch (_: IllegalArgumentException) {
            return null
        }
    val apk = url.resolve(manifest.apk)
    val isValid =
        manifest.size in 1..apkMaxBytes && sha256Form.matches(manifest.sha256) && apk?.scheme == url.scheme
    return if (isValid) manifest.copy(apk = apk.toString()) else null
}
