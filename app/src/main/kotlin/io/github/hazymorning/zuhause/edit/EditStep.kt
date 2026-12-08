package io.github.hazymorning.zuhause.edit

import io.github.hazymorning.zuhause.layout.LayoutChange
import io.github.hazymorning.zuhause.layout.LayoutChangeRecord

/** What an edit step did, as the note after Undo says it. */
enum class EditStep {
    Removed,
    Added,
    Moved,
    Sized,
    Renamed,
    Glyph,
    Form,
    Picture,
    Room,
    Section,
    Bundle,
    Menu,
    Reset,
    Changed,
}

/**
 * What the edit step did that led from the record [before] to the record [after]: by the tabs, where it arranged the
 * bottom menu; else by the changes it wrote, the first telling one of them; else, where it only took changes away, by
 * those: what was taken off a page came back, a setting went back to its own, or, of several kinds at once, a reset.
 */
fun editStep(before: LayoutChangeRecord, after: LayoutChangeRecord): EditStep {
    val written = after.changes - before.changes.toSet()
    val dropped = before.changes - after.changes.toSet()
    return when {
        before.tabs != after.tabs -> EditStep.Menu
        written.isNotEmpty() -> written.firstNotNullOfOrNull(::telling) ?: written.minOf(::stepOf)
        dropped.all { it is LayoutChange.Hide || it is LayoutChange.HideIn } && dropped.isNotEmpty() -> EditStep.Added
        dropped.map(::stepOf).distinct().size == 1 -> stepOf(dropped.first())
        else -> EditStep.Reset
    }
}

// What a step did by the first of its changes that tells it whatever else the step wrote: a favourite taken out or
// moved is written beside the pins that keep the others, and what was added is written before the move that places
// it. A section made without a name only takes a card added to a room that had none for its kind.
private fun telling(change: LayoutChange): EditStep? =
    when (change) {
        is LayoutChange.CreateRoom -> EditStep.Room
        is LayoutChange.CreateSection -> EditStep.Section
        is LayoutChange.CreateGroup -> EditStep.Section.takeIf { change.name.isNotBlank() }
        is LayoutChange.Hide, is LayoutChange.HideIn -> EditStep.Removed
        is LayoutChange.AddCard, is LayoutChange.Show -> EditStep.Added
        is LayoutChange.Move -> EditStep.Moved
        else -> null
    }

// What a step did by one of its changes alone; of several, the first kind in the steps' order counts.
private fun stepOf(change: LayoutChange): EditStep =
    when (change) {
        is LayoutChange.Hide, is LayoutChange.HideIn -> EditStep.Removed
        is LayoutChange.Show, is LayoutChange.ShowIn, is LayoutChange.AddCard -> EditStep.Added
        is LayoutChange.Move -> EditStep.Moved
        is LayoutChange.CreateGroup, is LayoutChange.CreateSection -> EditStep.Section
        is LayoutChange.Pin, is LayoutChange.Unpin, LayoutChange.KeepFavourites -> EditStep.Added
        is LayoutChange.Resize -> EditStep.Sized
        is LayoutChange.Rename -> EditStep.Renamed
        is LayoutChange.SetIcon -> EditStep.Glyph
        is LayoutChange.SetForm -> EditStep.Form
        is LayoutChange.SetBackdrop, is LayoutChange.SetImage -> EditStep.Picture
        is LayoutChange.CreateRoom -> EditStep.Room
        is LayoutChange.Bundle, is LayoutChange.Unbundle -> EditStep.Bundle
        is LayoutChange.SetAccent, is LayoutChange.SetCorners -> EditStep.Changed
    }
