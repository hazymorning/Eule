package io.github.hazymorning.zuhause.card

import io.github.hazymorning.zuhause.design.icon.Glyph
import io.github.hazymorning.zuhause.haclient.VacuumAction
import io.github.hazymorning.zuhause.haclient.VacuumPhase
import java.util.Locale

/**
 * What a tap on a robot vacuum's tile asks of it, by what it does now and what it [can] do: in its dock, standing
 * or paused, it starts or resumes a run; cleaning, it pauses, or where it cannot pause heads home or stops. On its
 * way home or stuck it is asked nothing from its tile, whose tap opens its sheet; null then, or where it cannot.
 */
fun vacuumTap(phase: VacuumPhase, can: Set<VacuumAction>): VacuumAction? =
    when (phase) {
        VacuumPhase.Docked, VacuumPhase.Idle, VacuumPhase.Paused -> listOf(VacuumAction.Start)
        VacuumPhase.Cleaning -> listOf(VacuumAction.Pause, VacuumAction.ReturnHome, VacuumAction.Stop)
        VacuumPhase.Returning, VacuumPhase.Error -> emptyList()
    }.firstOrNull { it in can }

/**
 * The main action of a robot vacuum's sheet, its wide button: a run pauses while it cleans, and starts, or resumes,
 * at any other time, on its way home too, where it then cleans on; null where it [can] do neither.
 */
fun vacuumMain(phase: VacuumPhase, can: Set<VacuumAction>): VacuumAction? =
    (if (phase == VacuumPhase.Cleaning) VacuumAction.Pause else VacuumAction.Start).takeIf { it in can }

/**
 * The keys under the main action of a robot vacuum's sheet: those it [can] do that make sense now. It stops only while
 * it is out on a run or on its way home, and heads home only while it is neither home nor on its way there; it can be
 * found at any time. It cleans the spot it stands on only while it stands still away from its dock, set down there or
 * paused: in its dock the spot would be the dock's, and a run or its way home would end for it.
 */
fun vacuumKeys(phase: VacuumPhase, can: Set<VacuumAction>): List<VacuumAction> =
    keys.filter { action ->
        action in can &&
            when (action) {
                VacuumAction.Stop -> phase !in atRest
                VacuumAction.ReturnHome -> phase != VacuumPhase.Docked && phase != VacuumPhase.Returning
                VacuumAction.CleanSpot -> phase in standingOut
                else -> true
            }
    }

/** The sign of [action], on a tile's round button and on a key of the sheet. */
fun vacuumGlyph(action: VacuumAction): Glyph =
    when (action) {
        VacuumAction.Start -> Glyph.Play
        VacuumAction.Pause -> Glyph.Pause
        VacuumAction.Stop -> Glyph.Stop
        VacuumAction.ReturnHome -> Glyph.Dock
        VacuumAction.Locate -> Glyph.Locate
        VacuumAction.CleanSpot -> Glyph.Spot
    }

/** A suction level in one spelling of the many integrations use ("Max Plus", "max-plus"), to look its name up by. */
fun suctionKey(speed: String): String = speed.trim().lowercase(Locale.ROOT).replace(separators, "_")

/** A suction level the app has no name for, as its integration spells it: its words apart, the first capitalised. */
fun suctionFallback(speed: String, locale: Locale): String =
    speed.trim().replace(separators, " ").replaceFirstChar { it.titlecase(locale) }

private val separators = Regex("[\\s_-]+")

private val keys = listOf(VacuumAction.Stop, VacuumAction.ReturnHome, VacuumAction.Locate, VacuumAction.CleanSpot)

private val atRest = setOf(VacuumPhase.Docked, VacuumPhase.Idle)

// Where a robot stands still away from its dock: set down somewhere, or paused on a run.
private val standingOut = setOf(VacuumPhase.Idle, VacuumPhase.Paused)
