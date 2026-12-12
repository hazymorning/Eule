package io.github.hazymorning.balm.web

import io.github.hazymorning.balm.data.DashboardLook
import io.github.hazymorning.balm.data.Settings
import io.github.hazymorning.balm.ha.HaJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The look a dashboard declares reaches the app as its page reports it, with only what the app can use, and stays. */
class PageLookTest {
    private fun reported(dark: Boolean, look: JsonObject?) = buildJsonObject {
        put("t", "look")
        put("dark", dark)
        put("look", look ?: JsonNull)
        put("load", 1)
    }

    @Test
    fun aDeclaredLookIsReadAsColorsAndARadius() {
        val look = PageHost.readLook(
            reported(
                dark = true,
                look = buildJsonObject {
                    put("page", "rgb(26, 25, 24)")
                    put("surface", "rgb(37, 36, 34)")
                    put("raised", "rgb(49, 46, 42)")
                    put("ink", "rgb(228, 223, 216)")
                    put("inkMuted", "rgb(156, 150, 141)")
                    put("radius", 22.5)
                },
            ),
        )
        assertEquals(
            DashboardLook(
                page = 0xFF1A1918.toInt(),
                surface = 0xFF252422.toInt(),
                raised = 0xFF312E2A.toInt(),
                ink = 0xFFE4DFD8.toInt(),
                inkMuted = 0xFF9C968D.toInt(),
                radius = 22.5f,
                dark = true,
            ),
            look,
        )
        assertTrue(look!!.colored)
    }

    @Test
    fun aPageThatDeclaresNoLookHasNone() {
        assertNull(PageHost.readLook(reported(dark = false, look = null)))
        assertNull(PageHost.readLook(reported(dark = false, look = JsonObject(emptyMap()))))
        assertNull(PageHost.readLook(buildJsonObject { put("t", "look") }))
    }

    @Test
    fun whatTheAppCannotUseIsLeftOut() {
        val look = PageHost.readLook(
            reported(
                dark = false,
                look = buildJsonObject {
                    put("page", "rgb(247, 245, 241)")
                    put("surface", "rgb(239, 234, 226)")
                    put("raised", "a color of its own")
                    put("ink", "rgb(31, 29, 26)")
                    put("inkMuted", "rgba(0, 0, 0, 0.5)")
                    put("radius", -4)
                },
            ),
        )
        assertEquals(DashboardLook(page = 0xFFF7F5F1.toInt(), surface = 0xFFEFEAE2.toInt(), ink = 0xFF1F1D1A.toInt()), look)
        assertTrue(look!!.colored)
    }

    @Test
    fun aLookColorsOnlyWithAPageASurfaceAndAnInk() {
        // Without a surface that the app can use, only the corners remain; without them as well, nothing does.
        val corners = PageHost.readLook(
            reported(
                dark = false,
                look = buildJsonObject {
                    put("page", "rgb(247, 245, 241)")
                    put("surface", "rgba(255, 255, 255, 0.4)")
                    put("ink", "rgb(31, 29, 26)")
                    put("radius", 16)
                },
            ),
        )
        assertEquals(16f, corners!!.radius)
        assertFalse(corners.colored)
        assertNull(
            PageHost.readLook(
                reported(
                    dark = false,
                    look = buildJsonObject {
                        put("page", "rgb(247, 245, 241)")
                        put("raised", "rgb(255, 255, 255)")
                    },
                ),
            ),
        )
    }

    @Test
    fun theLooksByDayAndAtNightAreKeptSideBySide() {
        val day = DashboardLook(page = 0xFFF7F5F1.toInt(), surface = 0xFFEFEAE2.toInt(), ink = 0xFF1F1D1A.toInt(), radius = 24f)
        val night = DashboardLook(page = 0xFF1A1918.toInt(), surface = 0xFF252422.toInt(), ink = 0xFFE4DFD8.toInt(), radius = 24f, dark = true)
        val kept = Settings().withDashboardLook(day, dark = false).withDashboardLook(night, dark = true)
        assertEquals(day, kept.dashboardLook(dark = false))
        assertEquals(night, kept.dashboardLook(dark = true))
        // The same look told again changes nothing, so the settings are not written for it.
        assertEquals(kept, kept.withDashboardLook(day, dark = false))
        assertEquals(kept, kept.withDashboardLook(night, dark = true))
        // Kept for the next start, as the settings are written and read again.
        assertEquals(kept, HaJson.decodeFromString(Settings.serializer(), HaJson.encodeToString(Settings.serializer(), kept)))
        // A newer look takes the place of the one of its light or dark; a page that declares none clears only that one.
        val calmer = day.copy(radius = 16f)
        assertEquals(calmer, kept.withDashboardLook(calmer, dark = false).dashboardLook(dark = false))
        val cleared = kept.withDashboardLook(null, dark = true)
        assertEquals(day, cleared.dashboardLook(dark = false))
        assertNull(cleared.dashboardLook(dark = true))
    }
}
