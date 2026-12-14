package io.github.hazymorning.malu.web

import android.view.KeyEvent
import android.view.MotionEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PageInputTest {
    @Test
    fun aTouchBeginsAsAFingerGoesDown() {
        assertTrue(startsInput(MotionEvent.ACTION_DOWN))
        assertTrue(startsInput(MotionEvent.ACTION_POINTER_DOWN))
        assertFalse(startsInput(MotionEvent.ACTION_MOVE))
        assertFalse(startsInput(MotionEvent.ACTION_UP))
        assertFalse(startsInput(MotionEvent.ACTION_POINTER_UP))
        assertFalse(startsInput(MotionEvent.ACTION_CANCEL))
    }

    @Test
    fun keysThatNeverReachThePageAreNoInputOfIts() {
        // Turning the sound down or going back on the dashboard gives a page waiting for a touch no window.
        val held = listOf(
            KeyEvent.KEYCODE_VOLUME_UP, KeyEvent.KEYCODE_VOLUME_DOWN, KeyEvent.KEYCODE_VOLUME_MUTE, KeyEvent.KEYCODE_BACK,
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_HOME, KeyEvent.KEYCODE_POWER, KeyEvent.KEYCODE_CALL,
            KeyEvent.KEYCODE_ENDCALL, KeyEvent.KEYCODE_HEADSETHOOK, KeyEvent.KEYCODE_CAMERA, KeyEvent.KEYCODE_FOCUS,
        )
        for (key in held) assertFalse("key $key", reachesPage(key))
        // The page receives these, the media keys among them.
        val passed = listOf(
            KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_SPACE, KeyEvent.KEYCODE_TAB, KeyEvent.KEYCODE_DPAD_CENTER,
            KeyEvent.KEYCODE_A, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE,
        )
        for (key in passed) assertTrue("key $key", reachesPage(key))
    }

    @Test
    fun theBinLightsAndThePhoneBuzzesOnlyInTheUsersDrag() {
        // A page alternating over and off the bin by itself, also while the dashboard is edited.
        assertNull(dragOverBin("over", bin = true, editing = true, recentInput = false))
        assertNull(dragOverBin("start", bin = false, editing = true, recentInput = false))
        // Outside of editing there is no bin.
        assertNull(dragOverBin("over", bin = true, editing = false, recentInput = true))
        assertEquals(false, dragOverBin("start", bin = false, editing = true, recentInput = true))
        assertEquals(true, dragOverBin("over", bin = true, editing = true, recentInput = true))
        // An end always counts, so that the app never keeps the bin, but never over it: a page ending drags one after
        // another by itself does not buzz.
        assertEquals(false, dragOverBin("end", bin = true, editing = false, recentInput = false))
        assertEquals(false, dragOverBin("end", bin = true, editing = true, recentInput = true))
    }
}
