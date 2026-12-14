package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.Library
import io.github.hazymorning.balm.ha.EntitySnapshot
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OpeningPageTest {
    private val page = PageBuilder.dashboard(Library(emptyList()), EntitySnapshot(), Insets(), "en")

    @Test
    fun `the page the app opens with is marked, next to the number of its load`() {
        val html = PageBuilder.forLoad(page.html, 1, opening = true)
        assertTrue(html, html.contains("""<meta name="balm-load" content="1" data-opening>"""))
    }

    @Test
    fun `a page loaded later is not`() {
        val html = PageBuilder.forLoad(page.html, 2)
        assertTrue(html, html.contains("""<meta name="balm-load" content="2">"""))
        assertFalse(html, html.contains("data-opening"))
    }
}
