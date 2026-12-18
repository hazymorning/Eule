package io.github.hazymorning.malu.web

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ForwardedTest {
    @Test
    fun picturesAndStaticFilesComeFromHomeAssistant() {
        val forwarded = listOf(
            "/local/floorplan.png", "/api/image_proxy/image.door", "/api/camera_proxy/camera.yard",
            "/api/media_player_proxy/media_player.kitchen", "/api/image/serve/abc/512x512", "/media/local/a.jpg",
            "/static/icons/favicon.ico", "/hacsfiles/card/card.js",
        )
        for (path in forwarded) assertTrue(path, forwarded(path))
    }

    @Test
    fun nothingElseOfItsApiOrLogin() {
        val refused = listOf(
            "/api/webhook/garage", "/api/states", "/api/services/lock/unlock", "/auth/token", "/auth/authorize", "/",
            "/localfile.png", "/local", "/api/camera_proxy_stream/camera.yard", "//local/a.png",
        )
        for (path in refused) assertFalse(path, forwarded(path))
    }
}
