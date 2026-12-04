package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun `the sheet's main action pauses a run and starts at any other time`() {
        assertEquals(VacuumAction.Pause, vacuumMain(VacuumPhase.Cleaning, all))
        assertEquals(VacuumAction.Start, vacuumMain(VacuumPhase.Returning, all))
        assertEquals(VacuumAction.Start, vacuumMain(VacuumPhase.Paused, all))
        assertNull(vacuumMain(VacuumPhase.Cleaning, all - VacuumAction.Pause))
    }

    @Test
    fun `the sheet's keys are those the vacuum has that make sense now`() {
        val keys = listOf(VacuumAction.Stop, VacuumAction.ReturnHome, VacuumAction.Locate, VacuumAction.CleanSpot)
        assertEquals(keys - VacuumAction.CleanSpot, vacuumKeys(VacuumPhase.Cleaning, all))
        assertEquals(keys, vacuumKeys(VacuumPhase.Paused, all))
        assertEquals(keys - VacuumAction.Stop, vacuumKeys(VacuumPhase.Idle, all))
        assertEquals(listOf(VacuumAction.Locate), vacuumKeys(VacuumPhase.Docked, all))
        assertEquals(listOf(VacuumAction.Stop, VacuumAction.Locate), vacuumKeys(VacuumPhase.Returning, all))
        assertEquals(listOf(VacuumAction.Stop), vacuumKeys(VacuumPhase.Cleaning, setOf(VacuumAction.Stop)))
    }

    @Test
    fun `a spot is cleaned only where the vacuum stands still away from its dock`() {
        val spot = setOf(VacuumAction.CleanSpot)
        assertEquals(listOf(VacuumAction.CleanSpot), vacuumKeys(VacuumPhase.Idle, spot))
        assertEquals(listOf(VacuumAction.CleanSpot), vacuumKeys(VacuumPhase.Paused, spot))
        for (phase in listOf(VacuumPhase.Docked, VacuumPhase.Cleaning, VacuumPhase.Returning, VacuumPhase.Error)) {
            assertEquals(emptyList<VacuumAction>(), vacuumKeys(phase, spot))
        }
    }

    @Test
    fun `suction levels spelled apart are one level, and an unknown one reads as spelled`() {
        assertEquals("max_plus", suctionKey(" Max Plus "))
        assertEquals("max_plus", suctionKey("max-plus"))
        assertEquals("max+", suctionKey("Max+"))
        assertEquals("Mop only", suctionFallback("mop_only", Locale.GERMAN))
    }
}
