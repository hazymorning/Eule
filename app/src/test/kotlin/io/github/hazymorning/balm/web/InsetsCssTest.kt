package io.github.hazymorning.balm.web

import org.junit.Assert.assertTrue
import org.junit.Test

class InsetsCssTest {
    @Test
    fun `the edges of the back gesture reach the page next to the bars`() {
        val css = PageBuilder.insetsCss(Insets(top = 24, bottom = 16, edgeLeft = 30, edgeRight = 28))
        assertTrue(css, css.contains("--balm-inset-top:24px"))
        assertTrue(css, css.contains("--balm-edge-left:30px"))
        assertTrue(css, css.contains("--balm-edge-right:28px"))
    }

    @Test
    fun `with buttons for navigation the edges are free`() {
        val css = PageBuilder.insetsCss(Insets(top = 24, bottom = 48, bar = 48))
        assertTrue(css, css.contains("--balm-edge-left:0px"))
        assertTrue(css, css.contains("--balm-edge-right:0px"))
    }
}
