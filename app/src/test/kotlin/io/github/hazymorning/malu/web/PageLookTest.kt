package io.github.hazymorning.malu.web

import io.github.hazymorning.malu.data.DashboardLook
import io.github.hazymorning.malu.data.Settings
import io.github.hazymorning.malu.ha.HaJson
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PageLookTest {
    private fun reported(dark: Boolean, look: JsonObject?) = buildJsonObject {
        put("t", "look")
        put("dark", dark)
        put("look", look ?: JsonNull)
        put("load", 1)
    }

    @Test
    fun aDeclaredLookIsReadAsColorsAndARadius() {
        val look = readLook(
            reported(
                dark = true,
                look = buildJsonObject {
                    put("page", "#1a1918")
                    put("surface", "#252422")
                    put("raised", "#312E2A")
                    put("ink", "#e4dfd8ff")
                    put("inkMuted", "#9c968d")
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
    }

    @Test
    fun aPageThatDeclaresNoLookHasNone() {
        assertNull(readLook(reported(dark = false, look = null)))
        assertNull(readLook(reported(dark = false, look = JsonObject(emptyMap()))))
        assertNull(readLook(buildJsonObject { put("t", "look") }))
    }

    @Test
    fun whatTheAppCannotUseIsLeftOut() {
        val look = readLook(
            reported(
                dark = false,
                look = buildJsonObject {
                    put("page", "#f7f5f1")
                    put("surface", "rgb(239, 234, 226)")
                    put("raised", "#fff")
                    put("ink", "#1f1d1a")
                    put("inkMuted", "#00000080")
                    put("radius", -4)
                },
            ),
        )
        assertEquals(DashboardLook(page = 0xFFF7F5F1.toInt(), ink = 0xFF1F1D1A.toInt()), look)
    }

    @Test
    fun aPageColorAloneStillColorsTheWindow() {
        val look = readLook(reported(dark = false, look = buildJsonObject { put("page", "#f7f5f1") }))
        assertEquals(DashboardLook(page = 0xFFF7F5F1.toInt()), look)
        assertEquals(0xFFF7F5F1.toInt(), Settings().withDashboardLook(look, dark = false).dashboardLook(dark = false)?.page)
        assertNull(Settings().withDashboardLook(look, dark = false).dashboardLook(dark = true))
    }

    @Test
    fun theLooksByDayAndAtNightAreKeptSideBySide() {
        val day = DashboardLook(page = 0xFFF7F5F1.toInt(), surface = 0xFFEFEAE2.toInt(), ink = 0xFF1F1D1A.toInt(), radius = 24f)
        val night = DashboardLook(page = 0xFF1A1918.toInt(), surface = 0xFF252422.toInt(), ink = 0xFFE4DFD8.toInt(), radius = 24f, dark = true)
        val kept = Settings().withDashboardLook(day, dark = false).withDashboardLook(night, dark = true)
        assertEquals(day, kept.dashboardLook(dark = false))
        assertEquals(night, kept.dashboardLook(dark = true))
        assertEquals(kept, kept.withDashboardLook(day, dark = false))
        assertEquals(kept, kept.withDashboardLook(night, dark = true))
        assertEquals(kept, HaJson.decodeFromString(Settings.serializer(), HaJson.encodeToString(Settings.serializer(), kept)))
        val calmer = day.copy(radius = 16f)
        assertEquals(calmer, kept.withDashboardLook(calmer, dark = false).dashboardLook(dark = false))
        val cleared = kept.withDashboardLook(null, dark = true)
        assertEquals(day, cleared.dashboardLook(dark = false))
        assertNull(cleared.dashboardLook(dark = true))
    }

    @Test
    fun settingsOfAnEarlierVersionStillRead() {
        val stored = """{"dashboardBackground":-1,"dashboardBackgroundDark":true,"lookForUpdates":false}"""
        assertEquals(Settings(lookForUpdates = false), HaJson.decodeFromString(Settings.serializer(), stored))
    }
}
