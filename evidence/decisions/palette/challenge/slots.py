"""Favourite's generated hue rule: 10 slots, hash slot, taken -> step 3 (creation order).
How often does removing one room (or one room leaving the visible set) repaint another?"""
import random
def assign(rooms, n=10, step=3):
    taken, out = set(), {}
    for r, s in rooms:
        k = 0
        while (s + k * step) % n in taken and k < n: k += 1
        slot = (s + k * step) % n; taken.add(slot) if len(taken) < n else None; out[r] = slot
        if len(taken) >= n: taken = set()
    return out
random.seed(3)
for count in (5, 9, 14):
    rep = tot = 0
    for _ in range(20000):
        rooms = [(i, random.randrange(10)) for i in range(count)]
        a = assign(rooms); j = random.randrange(count)
        b = assign([x for x in rooms if x[0] != j])
        tot += 1; rep += any(a[r] != b[r] for r in b)
    print(f"{count} rooms: P(removing one random room repaints another) = {rep/tot:.2f}")
