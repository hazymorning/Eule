package io.github.hazymorning.zuhause.layout

import kotlinx.serialization.Serializable

/**
 * What `layout_changes.json` holds: the compacted changes, the undo steps (each the changes as they were before one
 * edit step, newest last), the proposal answer, whether Home shows all its rooms as a grid ([isRoomGrid]) and the
 * bottom navigation's tabs as Settings arranged them ([tabs], in their order; empty as they come); no reset and no
 * undo touches the last three. A move's placements are a map with structured keys, so the record is written by a Json
 * that allows them.
 */
@Serializable
public data class LayoutChangeRecord(
    public val version: Int = 1,
    public val serverId: String = "",
    @Serializable(with = TolerantListSerializer::class)
    public val changes: List<LayoutChange> = emptyList(),
    public val undo: List<
        @Serializable(with = TolerantListSerializer::class)
        List<LayoutChange>,
        > = emptyList(),
    public val proposalAnswer: ProposalAnswer? = null,
    public val isRoomGrid: Boolean = false,
    public val tabs: List<TabChoice> = emptyList(),
)

public fun LayoutChangeRecord.with(change: LayoutChange, generated: GeneratedLayout): LayoutChangeRecord =
    with(listOf(change), generated)

/** Records one edit step that writes several changes, undone as one. */
public fun LayoutChangeRecord.with(step: List<LayoutChange>, generated: GeneratedLayout): LayoutChangeRecord =
    recorded((changes + step).compact(generated), generated)

public fun LayoutChangeRecord.reset(scope: ResetScope, generated: GeneratedLayout): LayoutChangeRecord =
    recorded(changes.reset(scope, generated), generated)

/** The record as it was before the latest edit step. There is no redo. */
public fun LayoutChangeRecord.undone(): LayoutChangeRecord =
    if (undo.isEmpty()) this else copy(changes = undo.last(), undo = undo.dropLast(1))

public val LayoutChangeRecord.canUndo: Boolean get() = undo.isNotEmpty()

private fun LayoutChangeRecord.recorded(next: List<LayoutChange>, generated: GeneratedLayout): LayoutChangeRecord {
    val current = changes.compact(generated)
    return if (next == current) this else copy(changes = next, undo = (undo + listOf(current)).takeLast(UNDO_LIMIT))
}

private const val UNDO_LIMIT = 20
