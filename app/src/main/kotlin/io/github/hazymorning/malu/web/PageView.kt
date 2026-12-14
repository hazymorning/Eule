package io.github.hazymorning.malu.web

import android.content.Context
import android.os.Bundle
import android.view.KeyEvent
import android.view.accessibility.AccessibilityNodeInfo
import android.view.accessibility.AccessibilityNodeProvider
import android.webkit.WebView

/**
 * The WebView of a dashboard page. A key press, and a click, long press or value that a service such as TalkBack,
 * Switch Access or Voice Access gives the page for the user, count as the user's input, as a touch does: what only runs
 * right after a tap also runs after a tap made that way.
 */
internal class PageView(context: Context) : WebView(context) {
    var onUserInput: () -> Unit = {}
    private var own: AccessibilityNodeProvider? = null
    private var counting: AccessibilityNodeProvider? = null

    // Keys reach the page only through here, and no page can make one.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) onUserInput()
        return super.dispatchKeyEvent(event)
    }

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
            if (action in INPUT_ACTIONS || adjusts) onUserInput()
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
