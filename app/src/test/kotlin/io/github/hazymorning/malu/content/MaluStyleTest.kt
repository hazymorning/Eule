package io.github.hazymorning.malu.content

import org.junit.Assert.assertNull
import org.junit.Test

class MaluStyleTest {
    @Test
    fun theCurrentStyleStaysAsItIs() {
        assertNull(MaluStyle.renewal(MaluStyle.STYLESHEET))
        assertNull(MaluStyle.renewal(MaluStyle.SCRIPT))
    }

    @Test
    fun aChangedCopyIsTheUsersOwn() {
        assertNull(MaluStyle.renewal(MaluStyle.SCRIPT + "\n// mine"))
        assertNull(MaluStyle.renewal(MaluStyle.STYLESHEET.replace("#F7F5F1", "#FFFFFF")))
    }
}
