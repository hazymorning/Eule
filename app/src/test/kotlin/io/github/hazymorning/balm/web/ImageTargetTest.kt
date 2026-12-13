package io.github.hazymorning.balm.web

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ImageTargetTest {
    @Test
    fun aPictureOverHttpOrHttpsIsFetchedAsAddressed() {
        val home = "http://192.168.178.65:9925/api/media/recipes/a31f/images/min-original.webp?version=GZGR"
        assertEquals(home, imageTarget(home).toString())
        assertEquals("https://example.org/a.png", imageTarget(" https://example.org/a.png ").toString())
    }

    @Test
    fun anythingElseIsRefused() {
        for (source in listOf(null, "", "javascript:alert(1)", "file:///data/data/x", "content://media/1", "data:image/png;base64,AA", "ftp://example.org/a.png", "/api/x.png")) {
            assertNull(source, imageTarget(source))
        }
    }
}
