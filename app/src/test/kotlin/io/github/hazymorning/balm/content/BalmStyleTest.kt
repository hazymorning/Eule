package io.github.hazymorning.balm.content

import org.junit.Assert.assertNull
import org.junit.Test

class BalmStyleTest {
    @Test
    fun theCurrentStyleStaysAsItIs() {
        assertNull(BalmStyle.renewal(BalmStyle.STYLESHEET))
        assertNull(BalmStyle.renewal(BalmStyle.SCRIPT))
    }

    @Test
    fun aChangedCopyIsTheUsersOwn() {
        assertNull(BalmStyle.renewal(BalmStyle.SCRIPT + "\n// mine"))
        assertNull(BalmStyle.renewal(BalmStyle.STYLESHEET.replace("#F7F5F1", "#FFFFFF")))
    }
}
