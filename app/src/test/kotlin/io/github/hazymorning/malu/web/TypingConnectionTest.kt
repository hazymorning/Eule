package io.github.hazymorning.malu.web

import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy

class TypingConnectionTest {
    private val reached = mutableListOf<String>()

    // Stands in for WebView's own connection and notes what reaches it.
    private val webView = Proxy.newProxyInstance(javaClass.classLoader, arrayOf(InputConnection::class.java)) { _, method, _ ->
        reached += method.name
        if (method.returnType == java.lang.Boolean.TYPE) true else null
    } as InputConnection

    @Test
    fun eachEditOfTheKeyboardCountsAsInput() {
        var inputs = 0
        val typing = TypingConnection(webView) { inputs++ }
        assertTrue(typing.setComposingText("hal", 1))
        assertTrue(typing.commitText("hallo", 1))
        assertTrue(typing.deleteSurroundingText(1, 0))
        assertTrue(typing.deleteSurroundingTextInCodePoints(1, 0))
        assertTrue(typing.sendKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER)))
        assertTrue(typing.performEditorAction(EditorInfo.IME_ACTION_DONE))
        assertTrue(typing.commitText("ok", 1, null))
        assertTrue(typing.setComposingText("o", 1, null))
        assertEquals(8, inputs)
        // Each edit still reaches the page.
        assertEquals(
            listOf(
                "setComposingText", "commitText", "deleteSurroundingText", "deleteSurroundingTextInCodePoints",
                "sendKeyEvent", "performEditorAction", "commitText", "setComposingText",
            ),
            reached,
        )
    }
}
