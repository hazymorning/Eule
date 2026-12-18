package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.CappedStream
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream

/**
 * Fetches the pictures of other servers, which a page may not reach itself. A request alone may switch something at
 * home, so only an address that Home Assistant names, one of [named], is ever asked for.
 */
internal class PictureProxy(client: Lazy<OkHttpClient>, private val named: () -> Set<HttpUrl>) {
    private val http by client

    sealed interface Answer {
        class Picture(val type: String, val body: InputStream) : Answer
        class Refused(val code: Int, val reason: String) : Answer
    }

    fun fetch(source: String?): Answer {
        val target = source?.toHttpUrlOrNull()?.takeIf { it in named() } ?: return Answer.Refused(403, "Forbidden")
        return try {
            val response = http.newCall(Request.Builder().url(target).header("Accept", "image/*").build()).execute()
            val type = response.body.contentType()
            if (!response.isSuccessful || type?.type != "image" || response.body.contentLength() > MOST_BYTES) {
                response.close()
                return Answer.Refused(if (response.isSuccessful) 415 else 502, "Not A Picture")
            }
            Answer.Picture("${type.type}/${type.subtype}", CappedStream(response.body.byteStream(), MOST_BYTES))
        } catch (e: IOException) {
            Answer.Refused(502, "Bad Gateway")
        }
    }

    private companion object {
        const val MOST_BYTES = 20L * 1024 * 1024
    }
}
