package io.github.hazymorning.malu.appupdate

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UpdateVersionTest {
    @Test
    fun `a release counts as newer by its numbers, not by its text`() {
        assertTrue(isNewer("0.1.2", "0.1.1"))
        assertTrue(isNewer("0.10.0", "0.9.0"))
        assertTrue(isNewer("1.0.0", "0.10.0"))
        assertFalse(isNewer("0.1.1", "0.1.1"))
        assertFalse(isNewer("0.9.0", "0.10.0"))
        assertFalse(isNewer("0.2.0-beta", "0.1.0"))
    }
}
