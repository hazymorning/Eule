package io.github.hazymorning.malu.appupdate

import io.github.hazymorning.malu.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class UpdateCheckTest {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After
    fun tearDown() {
        scope.cancel()
    }

    /** GitHub, as far as the check sees it, answering with [body]. */
    private fun answering(body: ResponseBody) = OkHttpClient.Builder().addInterceptor { chain ->
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(body).build()
    }.build()

    /** An answer that does not say its length up front, as a chunked one. */
    private fun unannounced(text: String) = Buffer().writeUtf8(text).asResponseBody()

    private fun checked(github: OkHttpClient): UpdateState = runBlocking {
        val updates = UpdateController(lazyOf(github), "0.1.1", scope, File("update"), { true }, { true }, { _, _ -> })
        updates.checkNow()
        withTimeout(10_000) { updates.state.first { it != UpdateState.Unknown && it != UpdateState.Checking } }
    }

    @Test
    fun aNewerReleaseIsOffered() {
        val apk = "https://github.com/hazymorning/Malu/releases/download/v0.2.0/Malu-0.2.0.apk"
        val release = """{"tag_name":"v0.2.0","assets":[{"name":"Malu-0.2.0.apk","browser_download_url":"$apk","size":5}]}"""
        assertEquals(UpdateState.Available("0.2.0", apk, 5), checked(answering(unannounced(release))))
    }

    @Test
    fun anAnswerLongerThanAnyReleaseIsAFailure() {
        val long = """{"tag_name":"v0.2.0","body":"${"a".repeat(1024 * 1024)}"}"""
        assertEquals(UpdateState.Failed, checked(answering(long.toResponseBody())))
        assertEquals(UpdateState.Failed, checked(answering(unannounced(long))))
    }

    @Test
    fun anUpdateThatIsNotNewerIsNotInstalled() {
        val folder = Files.createTempDirectory("update").toFile()
        val installed = mutableListOf<String>()
        val apk = "https://github.com/hazymorning/Malu/releases/download/v0.1.0/Malu-0.1.0.apk"
        val github = answering("apk!!".toResponseBody())
        val updates = UpdateController(lazyOf(github), "0.1.1", scope, folder, { true }, { false }, { _, version -> installed += version })
        updates.setInFront(true)
        updates.install(UpdateState.Available("0.1.0", apk, 5))
        val shown = runBlocking { withTimeout(10_000) { updates.messages.first { it.isNotEmpty() } } }
        assertEquals(R.string.update_not_newer, shown.single().text)
        assertTrue(installed.isEmpty())
        assertFalse(folder.exists())
    }

    @Test
    fun aCheckThatBreaksDownIsAFailure() {
        val broken = OkHttpClient.Builder().addInterceptor { throw IllegalStateException("no network stack") }.build()
        assertEquals(UpdateState.Failed, checked(broken))
    }
}
