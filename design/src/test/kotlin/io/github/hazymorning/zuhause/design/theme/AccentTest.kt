package io.github.hazymorning.zuhause.design.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/**
 * The accent as it is kept: Neutral, or an own colour by its hex code, each read back as it was kept. A choice kept
 * from before own colours stands for its colour, and anything else for Neutral, the default.
 */
class AccentTest {
    @Test
    fun `an accent is read back from the key it is kept under`() {
        val own = Accent.Own(checkNotNull(colourOfHex("#3A7D5C")))
        assertEquals("#3A7D5C", own.key)
        assertEquals(own, Accent.fromKey(own.key))
        assertEquals(Accent.Neutral, Accent.fromKey(Accent.Neutral.key))
    }

    @Test
    fun `a former accent stands for its colour, and anything else for the default`() {
        assertEquals(Accent.Own(checkNotNull(colourOfHex("#B45922"))), Accent.fromKey("Copper"))
        assertEquals(Accent.Default, Accent.fromKey("NordicMoss"))
        assertEquals(Accent.Default, Accent.fromKey(null))
        assertEquals(Accent.Neutral, Accent.Default)
    }

    @Test
    fun `a hex code is read in any case and with or without its hash, and only whole`() {
        assertEquals(colourOfHex("#3A7D5C"), colourOfHex("3a7d5c"))
        assertNull(colourOfHex("#3A7D5"))
        assertNull(colourOfHex("#3A7D5CF"))
        assertNull(colourOfHex("#3A7G5C"))
    }
}
