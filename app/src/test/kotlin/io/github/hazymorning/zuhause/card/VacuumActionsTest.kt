package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class VacuumActionsTest {
    private val all = VacuumAction.entries.toSet()

    @Test
    fun `a tap on the tile starts a vacuum at rest and resumes a paused one`() {
        assertEquals(VacuumAction.Start, vacuumTap(VacuumPhase.Docked, all))
        assertEquals(VacuumAction.Start, vacuumTap(VacuumPhase.Idle, all))
        assertEquals(VacuumAction.Start, vacuumTap(VacuumPhase.Paused, all))
    }

    @Test
    fun `a tap on the tile pauses a run, or sends it home or stops it where it cannot pause`() {
        assertEquals(VacuumAction.Pause, vacuumTap(VacuumPhase.Cleaning, all))
        assertEquals(VacuumAction.ReturnHome, vacuumTap(VacuumPhase.Cleaning, all - VacuumAction.Pause))
        assertEquals(VacuumAction.Stop, vacuumTap(VacuumPhase.Cleaning, setOf(VacuumAction.Stop)))
    }

    @Test
    fun `the tile asks nothing of a vacuum on its way home, stuck, or unable to`() {
        assertNull(vacuumTap(VacuumPhase.Returning, all))
        assertNull(vacuumTap(VacuumPhase.Error, all))
        assertNull(vacuumTap(VacuumPhase.Docked, all - VacuumAction.Start))
    }

    @Test
    fun `the sheet's main action pauses a run, or ends it, and starts at any other time`() {
        assertEquals(VacuumAction.Pause, vacuumMain(VacuumPhase.Cleaning, all))
        assertEquals(VacuumAction.Stop, vacuumMain(VacuumPhase.Cleaning, all - VacuumAction.Pause))
        assertEquals(VacuumAction.Start, vacuumMain(VacuumPhase.Returning, all))
        assertEquals(VacuumAction.Start, vacuumMain(VacuumPhase.Paused, all))
        assertNull(vacuumMain(VacuumPhase.Cleaning, all - VacuumAction.Pause - VacuumAction.Stop))
    }

    @Test
    fun `the sheet's foot holds home and find, those the vacuum has, whatever it does`() {
        assertEquals(listOf(VacuumAction.ReturnHome, VacuumAction.Locate), vacuumKeys(all))
        assertEquals(listOf(VacuumAction.Locate), vacuumKeys(setOf(VacuumAction.Locate, VacuumAction.CleanSpot)))
    }

    @Test
    fun `home does nothing while the vacuum is home or on its way, and find works at any time`() {
        assertFalse(vacuumKeyWorks(VacuumAction.ReturnHome, VacuumPhase.Docked))
        assertFalse(vacuumKeyWorks(VacuumAction.ReturnHome, VacuumPhase.Returning))
        for (phase in listOf(VacuumPhase.Cleaning, VacuumPhase.Paused, VacuumPhase.Idle, VacuumPhase.Error)) {
            assertTrue(vacuumKeyWorks(VacuumAction.ReturnHome, phase))
        }
        assertTrue(VacuumPhase.entries.all { vacuumKeyWorks(VacuumAction.Locate, it) })
    }

    @Test
    fun `suction levels spelled apart are one level, and an unknown one reads as spelled`() {
        assertEquals("max_plus", suctionKey(" Max Plus "))
        assertEquals("max_plus", suctionKey("max-plus"))
        assertEquals("max+", suctionKey("Max+"))
        assertEquals("Mop only", suctionFallback("mop_only", Locale.GERMAN))
    }
}
