package proto

/** What a stored change is about; the layout store keeps at most one change per key. */
data class ChangeKey(val verb: String, val target: String)

data class StoredChange(val key: ChangeKey, val value: String)

/** One edit as the user sees it. It may write several keys (a reset drops many, a move may touch two). */
data class EditStep(val label: String, val before: List<Pair<ChangeKey, Slot?>>)

/** Where a key stood before a step: its change and its index in the ordered store. */
data class Slot(val change: StoredChange, val index: Int)

/**
 * The ordered, compacted change store plus a bounded journal of steps. Undo puts every key a step touched back
 * exactly where it was, including its position, so applying the store in order reproduces the earlier layout.
 */
class EditHistory(private val capacity: Int = 50) {
    val changes = mutableListOf<StoredChange>()
    val steps = ArrayDeque<EditStep>()

    /** [writes]: key to its new change, or to null to drop it (back to automatic). */
    fun record(label: String, writes: List<Pair<ChangeKey, StoredChange?>>): Boolean {
        if (writes.isEmpty()) return false
        val before = writes.map { (key, _) ->
            val index = changes.indexOfFirst { it.key == key }
            key to (if (index >= 0) Slot(changes[index], index) else null)
        }
        for ((key, change) in writes) {
            changes.removeAll { it.key == key }
            if (change != null) changes += change
        }
        steps.addLast(EditStep(label, before))
        while (steps.size > capacity) steps.removeFirst()
        return true
    }

    fun undo(): EditStep? {
        val step = steps.removeLastOrNull() ?: return null
        for ((key, _) in step.before) changes.removeAll { it.key == key }
        step.before.mapNotNull { it.second }.sortedBy { it.index }.forEach { slot ->
            changes.add(slot.index.coerceAtMost(changes.size), slot.change)
        }
        return step
    }

    fun resetRoom(room: String) =
        record("Reset $room", changes.filter { it.key.target.startsWith("$room/") }.map { it.key to null })

    fun resetAll() = record("Reset everything", changes.map { it.key to null })
}
