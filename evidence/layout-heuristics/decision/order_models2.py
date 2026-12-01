"""Two-sided anchors against order snapshots, for one container.

A two-sided anchor stores only what the user did: "X now sits between P and N" (P, N = its neighbours
on screen at the moment of the drop). Applied in the order the user acted: put X after P if P is
there, else before N if N is there, else leave X where generation put it.
The snapshot model is options 2 and 3 (and the favourite): the container's whole order as the user
left it, newcomers inserted after their nearest generated predecessor.
"""
import random

def apply_snapshot(generated, snapshot):
    result = [c for c in snapshot if c in generated]
    for i, c in enumerate(generated):
        if c in result:
            continue
        preds = [p for p in generated[:i] if p in result]
        result.insert(result.index(preds[-1]) + 1 if preds else 0, c)
    return result

def apply_two_sided(generated, moves):           # moves: [(card, prev or None, next or None)]
    order = list(generated)
    for card, prev, nxt in moves:
        if card not in order:
            continue
        if prev is None:
            order.remove(card); order.insert(0, card)   # the user put it first
        elif prev in order:
            order.remove(card); order.insert(order.index(prev) + 1, card)
        elif nxt is not None and nxt in order:
            order.remove(card); order.insert(order.index(nxt), card)
        # both neighbours gone: it stays where generation put it
    return order

def drop(shown, card, index):
    """The user drags `card` to position `index` of what is shown; returns the new screen and the move."""
    s = [c for c in shown if c != card]
    s.insert(index, card)
    i = s.index(card)
    return s, (card, s[i - 1] if i > 0 else None, s[i + 1] if i + 1 < len(s) else None)

def record(moves, move):
    return [m for m in moves if m[0] != move[0]] + [move]   # latest change per card wins

# 1. The comparison's own case (comparison.md 4.1)
gen = list("ABCDE")
moves = []
shown, m = drop(gen, "E", 1); moves = record(moves, m)        # E behind A
shown, m = drop(shown, "C", 0); moves = record(moves, m)      # C to the front
assert apply_two_sided(gen, moves) == shown
snap = list(shown)
print("user sees          ", shown)
for label, g in (("new N after B     ", list("ABNCDE")), ("A removed         ", list("BCDE")),
                 ("B removed         ", list("ACDE"))):
    print(label, "two-sided", apply_two_sided(g, moves), " snapshot", apply_snapshot(g, snap))

# 2. Room row ordered by use: the user moves one room once; later use re-ranks the others
gen0 = ["Wohnzimmer", "Kueche", "Schlafzimmer", "Flur", "Bad", "Kinderzimmer"]
shown, m = drop(gen0, "Bad", 0)
later = ["Kueche", "Kinderzimmer", "Wohnzimmer", "Bad", "Flur", "Schlafzimmer"]   # generation after use moved on
print("\nroom row, Bad moved to the front once; later use ranks", later)
print("  two-sided:", apply_two_sided(later, [m]))
print("  snapshot: ", apply_snapshot(later, shown))

# 3. Fuzz
def log(moves, move, compact):
    return record(moves, move) if compact else moves + [move]

rng = random.Random(7)
trials = 3000
names = ("two-sided, full log", "two-sided, compacted", "snapshot")
stats = {k: {"reproduces": 0, "removal side effect": 0, "untouched follow re-sort": 0} for k in names}
for _ in range(trials):
    n = rng.randint(4, 10)
    gen = [f"c{i}" for i in range(n)]
    shown, full, comp = list(gen), [], []
    for _ in range(rng.randint(1, 4)):
        card = rng.choice(shown)
        shown, m = drop(shown, card, rng.randrange(len(shown)))
        full, comp = log(full, m, False), log(comp, m, True)
    snap = list(shown)
    moved = {m[0] for m in full}
    gone = rng.choice(gen)
    g2 = [c for c in gen if c != gone]
    expect = [c for c in shown if c != gone]
    g3 = list(gen); rng.shuffle(g3)
    for name, f in ((names[0], lambda g: apply_two_sided(g, full)), (names[1], lambda g: apply_two_sided(g, comp)),
                    (names[2], lambda g: apply_snapshot(g, snap))):
        st = stats[name]
        st["reproduces"] += f(gen) == shown
        st["removal side effect"] += f(g2) != expect
        out = f(g3)
        st["untouched follow re-sort"] += [c for c in out if c not in moved] == [c for c in g3 if c not in moved]
print(f"\nfuzz: {trials} random histories of 1-4 drags in containers of 4-10 cards")
for k in names:
    print(f"  {k:22}", {a: f"{b / trials:.1%}" for a, b in stats[k].items()})

# 4. Snapshot with moved ids: the snapshot fixes where the moved cards sit; the slots it gives to cards the
#    user never moved are filled in the current generated order (rooms by use, favourites by use).
def apply_slot_snapshot(generated, snapshot, moved):
    base = apply_snapshot(generated, snapshot)
    flowing = iter([c for c in generated if c not in moved])
    return [c if c in moved else next(flowing) for c in base]

rng = random.Random(7)
st = {"reproduces": 0, "removal side effect": 0, "untouched follow re-sort": 0, "moved keep relative order": 0}
for _ in range(trials):
    n = rng.randint(4, 10)
    gen = [f"c{i}" for i in range(n)]
    shown, moved = list(gen), set()
    for _ in range(rng.randint(1, 4)):
        card = rng.choice(shown)
        shown, _m = drop(shown, card, rng.randrange(len(shown)))
        moved.add(card)
    snap = list(shown)
    gone = rng.choice(gen)
    g2 = [c for c in gen if c != gone]
    g3 = list(gen); rng.shuffle(g3)
    st["reproduces"] += apply_slot_snapshot(gen, snap, moved) == shown
    st["removal side effect"] += apply_slot_snapshot(g2, snap, moved) != [c for c in shown if c != gone]
    out = apply_slot_snapshot(g3, snap, moved)
    st["untouched follow re-sort"] += [c for c in out if c not in moved] == [c for c in g3 if c not in moved]
    st["moved keep relative order"] += [c for c in out if c in moved] == [c for c in shown if c in moved]
print(f"  {'snapshot + moved ids':22}", {a: f"{b / trials:.1%}" for a, b in st.items()})
