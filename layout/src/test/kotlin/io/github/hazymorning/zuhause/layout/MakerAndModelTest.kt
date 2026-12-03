package io.github.hazymorning.zuhause.layout

import org.junit.Assert.assertEquals
import org.junit.Test

class MakerAndModelTest {
    @Test
    fun `a model that starts with its maker names the maker once`() {
        assertEquals("WiiM Ultra", makerAndModel(maker = "WiiM", model = "WiiM Ultra"))
    }

    @Test
    fun `a maker's first word is enough to be named already`() {
        assertEquals("Apple TV 4K", makerAndModel(maker = "Apple Inc.", model = "Apple TV 4K"))
    }

    @Test
    fun `the maker's name is matched without regard to case or marks`() {
        assertEquals("sonos One", makerAndModel(maker = "Sonos", model = "sonos One"))
    }

    @Test
    fun `a model that does not name its maker follows it`() {
        assertEquals("Signify Hue go", makerAndModel(maker = "Signify", model = "Hue go"))
    }

    @Test
    fun `a model without a maker stands alone`() {
        assertEquals("Hue go", makerAndModel(maker = null, model = "Hue go"))
        assertEquals("Hue go", makerAndModel(maker = "", model = "Hue go"))
    }
}
