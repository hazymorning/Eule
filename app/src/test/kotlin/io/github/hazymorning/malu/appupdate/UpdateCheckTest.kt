package io.github.hazymorning.malu.appupdate

import io.github.hazymorning.malu.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody
import okhttp3.ResponseBody.Companion.asResponseBody
import okhttp3.ResponseBody.Companion.toResponseBody
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class UpdateCheckTest {
    @get:Rule
    val folder = TemporaryFolder()

    private fun answering(body: ResponseBody) = OkHttpClient.Builder().addInterceptor { chain ->
        Response.Builder().request(chain.request()).protocol(Protocol.HTTP_1_1).code(200).message("OK").body(body).build()
    }.build()

    private fun unannounced(text: String) = Buffer().writeUtf8(text).asResponseBody()

    private suspend fun TestScope.checked(github: OkHttpClient): UpdateState {
        val updates = UpdateController(lazyOf(github), "0.1.1", backgroundScope, folder.newFolder(), { null }, { _, _ -> })
        updates.checkNow()
        return updates.state.first { it != UpdateState.Unknown && it != UpdateState.Checking }
    }

    @Test
    fun aNewerReleaseIsOffered() = runTest {
        val apk = "https://github.com/hazymorning/Malu/releases/download/v0.2.0/Malu-0.2.0.apk"
        val release = """{"tag_name":"v0.2.0","assets":[{"name":"Malu-0.2.0.apk","browser_download_url":"$apk","size":5}]}"""
        assertEquals(UpdateState.Available("0.2.0", apk, 5), checked(answering(unannounced(release))))
    }

    @Test
    fun anAnswerLongerThanAnyReleaseIsAFailure() = runTest {
        val long = """{"tag_name":"v0.2.0","body":"${"a".repeat(1024 * 1024)}"}"""
        assertEquals(UpdateState.Failed, checked(answering(long.toResponseBody())))
        assertEquals(UpdateState.Failed, checked(answering(unannounced(long))))
    }

    @Test
    fun anUpdateAndroidWouldRefuseIsNotInstalledAndItsDownloadGoes() = runTest {
        val downloads = folder.newFolder("update")
        val installed = mutableListOf<String>()
        val apk = "https://github.com/hazymorning/Malu/releases/download/v0.1.0/Malu-0.1.0.apk"
        val github = answering("apk!!".toResponseBody())
        val updates = UpdateController(
            lazyOf(github), "0.1.1", backgroundScope, downloads, { R.string.update_not_newer }, { _, version -> installed += version },
        )
        updates.setInFront(true)
        updates.install(UpdateState.Available("0.1.0", apk, 5))
        val shown = updates.messages.first { it.isNotEmpty() }
        assertEquals(R.string.update_not_newer, shown.single().text)
        assertTrue(installed.isEmpty())
        assertFalse(downloads.exists())
    }

    @Test
    fun aCheckThatBreaksDownIsAFailure() = runTest {
        val broken = OkHttpClient.Builder().addInterceptor { throw IllegalStateException("no network stack") }.build()
        assertEquals(UpdateState.Failed, checked(broken))
    }
}
