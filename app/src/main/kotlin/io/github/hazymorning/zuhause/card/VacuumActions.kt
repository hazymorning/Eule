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
 * The main action of a robot vacuum's sheet, its wide key under the head: a run pauses while it cleans, or ends where
 * it cannot pause, and starts, or resumes, at any other time, on its way home too, where it then cleans on; null where
 * it [can] do none of these.
 */
fun vacuumMain(phase: VacuumPhase, can: Set<VacuumAction>): VacuumAction? =
    if (phase == VacuumPhase.Cleaning) {
        listOf(VacuumAction.Pause, VacuumAction.Stop).firstOrNull { it in can }
    } else {
        VacuumAction.Start.takeIf { it in can }
    }

/**
 * The keys at the foot of a robot vacuum's sheet: home and find it, those it [can], always both, so that neither moves
 * as it goes about; one that does nothing now stands faded ([vacuumKeyWorks]).
 */
fun vacuumKeys(can: Set<VacuumAction>): List<VacuumAction> = footKeys.filter { it in can }

/**
 * Whether a key at the foot of the sheet does anything for a robot vacuum in [phase]: it heads home only while it is
 * neither home nor on its way there; it can be found at any time.
 */
fun vacuumKeyWorks(action: VacuumAction, phase: VacuumPhase): Boolean =
    action != VacuumAction.ReturnHome || phase !in homeward

/** The sign of [action], on a key of the vacuum's sheet. */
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

private val footKeys = listOf(VacuumAction.ReturnHome, VacuumAction.Locate)

// Where a robot is home, or on its way there.
private val homeward = setOf(VacuumPhase.Docked, VacuumPhase.Returning)
