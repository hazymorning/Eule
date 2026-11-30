"""Edit-mode data prototype: undo and the stored form of a move.

The move list shows a room's cards in a live order; every drop moves one card. Whatever is stored
must give back exactly the order the user saw at the moment of the drop, and undo must give back
exactly the screen before the last change. Three stored forms are compared over random sessions:

  anchor:  one Move(card, after) per card, last one wins (a card's later move replaces its earlier
           one and goes to the end of the list), applied in list order as "take the card out, put it
           after the anchor" on top of the generated order.
  anchor-full-log: the same Move changes, but every move is kept (no last-wins), applied in order.
  order:   one Order(room, cards) per room, last one wins: the whole order at drop time.

Undo is a stack of snapshots of the stored list (taken before each change), so it is exact by
construction; it is checked anyway. Sizes are measured as compact JSON of realistic records.
"""

import json
import random
import sys

GENERATED = [f"light.card_{i:02d}" for i in range(12)]


def apply_anchor(generated, moves):
    order = list(generated)
    for card, after in moves:
        if card not in order or (after is not None and after not in order):
            continue
        order.remove(card)
        order.insert(0 if after is None else order.index(after) + 1, card)
    return order


def store_anchor(stored, card, after):
    return [m for m in stored if m[0] != card] + [(card, after)]


def session(rng, drops):
    seen = list(GENERATED)
    anchor, full_log, order = [], [], None
    undo = []
    mismatches = {"anchor": 0, "anchor-full-log": 0, "order": 0}
    for _ in range(drops):
        undo.append((list(anchor), list(full_log), order, list(seen)))
        card = rng.choice(seen)
        rest = [c for c in seen if c != card]
        position = rng.randrange(len(rest) + 1)
        seen = rest[:position] + [card] + rest[position:]
        after = None if position == 0 else rest[position - 1]
        anchor = store_anchor(anchor, card, after)
        full_log = full_log + [(card, after)]
        order = list(seen)
        if apply_anchor(GENERATED, anchor) != seen:
            mismatches["anchor"] += 1
        if apply_anchor(GENERATED, full_log) != seen:
            mismatches["anchor-full-log"] += 1
        if order != seen:
            mismatches["order"] += 1
    undo_exact = True
    while undo:
        anchor, full_log, order, before = undo.pop()
        shown = order if order is not None else list(GENERATED)
        undo_exact &= shown == before
    return mismatches, undo_exact


def sizes():
    change = {"type": "resize", "card": "light.living_room_floor_lamp", "size": "wide", "madeAt": "2026-11-30T05:12:44Z"}
    one = len(json.dumps(change, separators=(",", ":")))
    order = {"type": "order", "room": "living_room", "cards": [f"light.living_room_lamp_{i:02d}" for i in range(14)], "madeAt": "2026-11-30T05:12:44Z"}
    order_size = len(json.dumps(order, separators=(",", ":")))
    lines = [f"one keyed change: {one} B; one room order of 14 cards: {order_size} B"]
    for changes, steps in [(30, 20), (60, 20), (300, 20)]:
        stored = changes * one
        lines.append(
            f"{changes} stored changes = {stored / 1024:.1f} KiB; with {steps} undo snapshots the file holds "
            f"{stored * (steps + 1) / 1024:.0f} KiB"
        )
    return lines


def main():
    rng = random.Random(int(sys.argv[1]) if len(sys.argv) > 1 else 7)
    totals = {"anchor": 0, "anchor-full-log": 0, "order": 0}
    sessions_with = {"anchor": 0, "anchor-full-log": 0, "order": 0}
    drops_total = 0
    undo_ok = True
    for _ in range(2000):
        drops = rng.randrange(1, 15)
        drops_total += drops
        mismatches, exact = session(rng, drops)
        undo_ok &= exact
        for key, value in mismatches.items():
            totals[key] += value
            sessions_with[key] += value > 0
    print(f"2000 random move-list sessions, {drops_total} drops, 12 cards in the room")
    for key in totals:
        print(
            f"  {key:16s}: stored form differs from the order on screen after {totals[key]} drops "
            f"({100 * totals[key] / drops_total:.1f} %), in {sessions_with[key]} sessions"
        )
    print(f"  undo by snapshot restores the previous screen every time: {undo_ok}")
    print("example where last-wins anchors go wrong:")
    seen = list(GENERATED[:5])
    stored = []
    for card, after in [("light.card_00", "light.card_03"), ("light.card_01", "light.card_00"), ("light.card_00", "light.card_04")]:
        rest = [c for c in seen if c != card]
        seen = rest[: rest.index(after) + 1] + [card] + rest[rest.index(after) + 1 :]
        stored = store_anchor(stored, card, after)
        print(f"  move {card[-2:]} after {after[-2:]}: screen {[c[-2:] for c in seen]}, stored form gives {[c[-2:] for c in apply_anchor(GENERATED[:5], stored)]}")
    for line in sizes():
        print(line)


if __name__ == "__main__":
    main()
