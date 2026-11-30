"""Rooms within a level ordered by use: decayed counts, re-ranked once per app start, with and without hysteresis.

Synthetic household over 90 days, two app starts a day: the living room is used most, the kitchen a close
second, the hallway little, the dining room little except for a phase of dinners on days 35 to 62.
Counts how often the room row changes order.
"""

import random

HALF_LIFE_DAYS = 14.0
MARGIN_FACTOR = 1.25
MARGIN_USES = 4.0
WARM_UP_USES = 15.0

rooms = ["living_room", "kitchen", "dining_room", "hallway"]          # registry order = order before any use
daily_rate = {"living_room": 6.0, "kitchen": 5.2, "dining_room": 1.0, "hallway": 2.0}


def score(events, room, day):
    return sum(0.5 ** ((day - d) / HALF_LIFE_DAYS) for d, r in events if r == room)


def rerank(previous, scores, hysteresis):
    order = list(previous)
    if hysteresis and sum(scores.values()) < WARM_UP_USES:
        return order
    if not hysteresis:
        return sorted(order, key=lambda r: (-scores[r], previous.index(r)))
    for i in range(1, len(order)):
        j = i
        while j > 0 and scores[order[j]] > scores[order[j - 1]] * MARGIN_FACTOR + MARGIN_USES:
            order[j - 1], order[j] = order[j], order[j - 1]
            j -= 1
    return order


def simulate(hysteresis, seed=7):
    rnd = random.Random(seed)
    events, order, changes, log = [], list(rooms), 0, []
    for day in range(90):
        for _ in range(2):        # two app starts a day
            scores = {r: score(events, r, day) for r in rooms}
            new = rerank(order, scores, hysteresis)
            if new != order:
                changes += 1
                log.append((day, new))
            order = new
        for r in rooms:
            rate = daily_rate[r]
            if r == "dining_room" and 35 <= day < 63:
                rate = 4.0      # a phase of dinners at home
            for _ in range(int(rnd.expovariate(1 / rate) + 0.5)):
                events.append((day, r))
    return changes, log, order


for h in (False, True):
    changes, log, final = simulate(h)
    print(f"hysteresis={h}: {changes} order changes in 180 starts; final {final}")
    for day, order in log[:8]:
        print(f"   day {day:2}: {order}")
