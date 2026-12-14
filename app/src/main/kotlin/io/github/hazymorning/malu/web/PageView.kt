package io.github.hazymorning.malu.web

import android.content.Context
import android.os.Build
import android.os.Bundle
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import android.view.inputmethod.InputConnectionWrapper
import android.view.inputmethod.TextAttribute
import android.webkit.WebView
import androidx.annotation.RequiresApi

/**
 * The WebView of a dashboard page. A press of a key that reaches the page, an edit of the keyboard, and a click, long
 * press or value that a service such as TalkBack, Switch Access or Voice Access gives the page for the user, count as
 * the user's input, as a touch does: what only runs right after a tap also runs after a tap made that way.
 */
internal class PageView(context: Context) : WebView(context) {
    /**
     * Called with whether the input starts, as a key press does, or goes on, as a held key repeats; on the main thread,
     * and for the keyboard's edits on the thread that WebView gives them.
     */
    @Volatile var onUserInput: (starts: Boolean) -> Unit = {}
    private var own: AccessibilityNodeProvider? = null
    private var counting: AccessibilityNodeProvider? = null

    // Keys reach the page only through here, and no page can make one.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && reachesPage(event.keyCode)) onUserInput(event.repeatCount == 0)
        return super.dispatchKeyEvent(event)
    }

    // Typing counts as keys do. A keyboard that only shows does not: a page raises it by focusing a field.
    override fun onCreateInputConnection(outAttrs: EditorInfo): InputConnection? =
        super.onCreateInputConnection(outAttrs)?.let { connection -> TypingConnection(connection) { onUserInput(true) } }

    override fun getAccessibilityNodeProvider(): AccessibilityNodeProvider? {
        val provider = super.getAccessibilityNodeProvider() ?: return null
        if (provider !== own) {
            own = provider
            counting = Counting(provider)
        }
        return counting
    }

    private inner class Counting(private val provider: AccessibilityNodeProvider) : AccessibilityNodeProvider() {
        override fun createAccessibilityNodeInfo(virtualViewId: Int): AccessibilityNodeInfo? =
            provider.createAccessibilityNodeInfo(virtualViewId)

        override fun addExtraDataToAccessibilityNodeInfo(
            virtualViewId: Int,
            info: AccessibilityNodeInfo,
            extraDataKey: String,
            arguments: Bundle?,
        ) = provider.addExtraDataToAccessibilityNodeInfo(virtualViewId, info, extraDataKey, arguments)

        // A service may ask without a text; WebView's own provider takes that.
        override fun findAccessibilityNodeInfosByText(text: String?, virtualViewId: Int): List<AccessibilityNodeInfo>? =
            provider.findAccessibilityNodeInfosByText(text, virtualViewId)

        override fun findFocus(focus: Int): AccessibilityNodeInfo? = provider.findFocus(focus)

        override fun performAction(virtualViewId: Int, action: Int, arguments: Bundle?): Boolean {
            // TalkBack moves a slider by scrolling it; scrolling the page along as it reads is no input.
            val adjusts = action in SCROLLS && provider.createAccessibilityNodeInfo(virtualViewId)?.rangeInfo != null
            if (action in INPUT_ACTIONS || adjusts) onUserInput(true)
            return provider.performAction(virtualViewId, action, arguments)
        }
    }

    private companion object {
        // Moving the accessibility focus is not among these: a service may move it by itself.
        val INPUT_ACTIONS = setOf(
            AccessibilityNodeInfo.ACTION_CLICK,
            AccessibilityNodeInfo.ACTION_LONG_CLICK,
            AccessibilityNodeInfo.ACTION_SET_TEXT,
            android.R.id.accessibilityActionSetProgress,
        )
        val SCROLLS = setOf(AccessibilityNodeInfo.ACTION_SCROLL_FORWARD, AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD)
    }
}

/**
 * Whether a key with [keyCode] reaches the page. WebView keeps these from every page, as Chrome does: the volume, back,
 * call and camera keys, among others. Pressed on the dashboard, such as to turn the sound down, they are no input of
 * the page's.
 */
internal fun reachesPage(keyCode: Int): Boolean = keyCode !in NOT_FOR_PAGE

private val NOT_FOR_PAGE = setOf(
    KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_BACK, KeyEvent.KEYCODE_CALL, KeyEvent.KEYCODE_ENDCALL,
    KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_CAMERA, KeyEvent.KEYCODE_FOCUS,
    KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_VOLUME_UP,
)

/**
 * The keyboard's connection to the page, which counts each edit the keyboard makes, as the user types, as input. Only
 * the keyboard calls it; the page's own changes to its fields never pass here. Each edit then goes on to WebView's own
 * [connection], as everything else does.
 */
internal class TypingConnection(private val connection: InputConnection, private val onInput: () -> Unit) :
    InputConnectionWrapper(connection, false) {
    override fun commitText(text: CharSequence?, newCursorPosition: Int): Boolean {
        onInput()
        return connection.commitText(text, newCursorPosition)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun commitText(text: CharSequence, newCursorPosition: Int, textAttribute: TextAttribute?): Boolean {
        onInput()
        return connection.commitText(text, newCursorPosition, textAttribute)
    }

    override fun setComposingText(text: CharSequence?, newCursorPosition: Int): Boolean {
        onInput()
        return connection.setComposingText(text, newCursorPosition)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    override fun setComposingText(text: CharSequence, newCursorPosition: Int, textAttribute: TextAttribute?): Boolean {
        onInput()
        return connection.setComposingText(text, newCursorPosition, textAttribute)
    }

    override fun deleteSurroundingText(beforeLength: Int, afterLength: Int): Boolean {
        onInput()
        return connection.deleteSurroundingText(beforeLength, afterLength)
    }

    override fun deleteSurroundingTextInCodePoints(beforeLength: Int, afterLength: Int): Boolean {
        onInput()
        return connection.deleteSurroundingTextInCodePoints(beforeLength, afterLength)
    }

    override fun sendKeyEvent(event: KeyEvent?): Boolean {
        onInput()
        return connection.sendKeyEvent(event)
    }

    override fun performEditorAction(editorAction: Int): Boolean {
        onInput()
        return connection.performEditorAction(editorAction)
    }
}
