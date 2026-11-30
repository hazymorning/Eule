"""Prototype of option 2: one immutable app state, pure reducers, pure derivation.

Replays the message orders measured on Home Assistant 2026.11.3 (probe.log) plus the cases a
phone adds (slider bursts, connection loss, process death) and checks what a card shows over time.
Python stands in for Kotlin; the shapes match the proposal one to one.
"""

from __future__ import annotations

import json
import random
import time
from dataclasses import dataclass, field, replace
from typing import Callable

PENDING_TIMEOUT_MS = 5000
ERROR_SHOWN_MS = 4000


# ---- domain (what :ha-client and :layout would expose) ---------------------------------------

@dataclass(frozen=True)
class ControlState:
    on: bool | None = None          # None: not an on/off control
    brightness: int | None = None   # percent
    position: int | None = None
    activity: str | None = None     # opening, closing, locking ... (transient states)
    last_run: str | None = None     # a scene's state is the time it was last activated
    unavailable: bool = False


@dataclass(frozen=True)
class Command:
    verb: str                        # turn_on, turn_off, set_brightness, open, run
    controls: tuple[str, ...]
    value: int | None = None

    def applied_to(self, s: ControlState) -> ControlState:
        """The optimistic projection shown within 100 ms."""
        if self.verb == "turn_on":
            return replace(s, on=True)
        if self.verb == "turn_off":
            return replace(s, on=False)
        if self.verb == "set_brightness":
            return replace(s, on=self.value > 0, brightness=self.value)
        if self.verb == "open":
            return replace(s, activity="opening")
        if self.verb == "run":
            return s
        raise ValueError(self.verb)

    def is_reflected_in(self, s: ControlState, before: ControlState) -> bool:
        """True once the real state shows the command took effect."""
        if self.verb == "turn_on":
            return s.on is True
        if self.verb == "turn_off":
            return s.on is False
        if self.verb == "set_brightness":
            return s.brightness is not None and abs(s.brightness - self.value) <= 1
        if self.verb == "open":
            return s.activity == "opening" or s.position == 100
        if self.verb == "run":
            return s != before                       # no lasting state: any change confirms
        raise ValueError(self.verb)


@dataclass(frozen=True)
class Home:
    names: dict[str, str]            # stands in for the registries (rooms, devices, controls)
    states: dict[str, ControlState]


# ---- the one app state ---------------------------------------------------------------------

@dataclass(frozen=True)
class Pending:
    command: Command
    seq: int
    sent_at: int
    before: ControlState


@dataclass(frozen=True)
class CommandError:
    reason: str                      # Refused, NoEffect, NotConnected
    shown_until: int


@dataclass(frozen=True)
class AppState:
    home: Home | None = None
    connection: str = "Reconnecting"  # Connected, Reconnecting, Offline
    pending: dict[str, Pending] = field(default_factory=dict)
    errors: dict[str, CommandError] = field(default_factory=dict)
    uses: dict[str, int] = field(default_factory=dict)
    next_seq: int = 1


# ---- reducers: pure, AppState -> AppState ----------------------------------------------------

def reconciled(state: AppState) -> AppState:
    """Drop every pending command the real state already reflects; unavailable ends it too."""
    keep = {}
    for cid, p in state.pending.items():
        real = state.home.states.get(cid)
        if real is None or real.unavailable or p.command.is_reflected_in(real, p.before):
            continue
        keep[cid] = p
    return replace(state, pending=keep)


def loaded(state: AppState, home: Home) -> AppState:
    """Registries and the first full snapshot after a (re)connect replace the home wholesale."""
    return reconciled(replace(state, home=home, connection="Connected"))


def states_changed(state: AppState, changes: dict[str, ControlState | None]) -> AppState:
    states = dict(state.home.states)
    for cid, s in changes.items():
        if s is None:
            states.pop(cid, None)
        else:
            states[cid] = s
    return reconciled(replace(state, home=replace(state.home, states=states)))


def connection_changed(state: AppState, connection: str) -> AppState:
    return replace(state, connection=connection)


def sent(state: AppState, command: Command, now: int) -> AppState:
    uses = dict(state.uses)
    errors = dict(state.errors)
    for cid in command.controls:
        uses[cid] = uses.get(cid, 0) + 1
        errors.pop(cid, None)
    if state.connection == "Offline":
        for cid in command.controls:
            errors[cid] = CommandError("NotConnected", now + ERROR_SHOWN_MS)
        return replace(state, uses=uses, errors=errors)
    pending = dict(state.pending)
    for cid in command.controls:
        pending[cid] = Pending(command, state.next_seq, now, state.home.states[cid])  # newer supersedes
    return replace(state, uses=uses, errors=errors, pending=pending, next_seq=state.next_seq + 1)


def failed(state: AppState, seq: int, reason: str, now: int) -> AppState:
    pending = {cid: p for cid, p in state.pending.items() if p.seq != seq}
    errors = dict(state.errors)
    for cid, p in state.pending.items():
        if p.seq == seq:
            errors[cid] = CommandError(reason, now + ERROR_SHOWN_MS)
    return replace(state, pending=pending, errors=errors)


def expired(state: AppState, seq: int, now: int) -> AppState:
    reason = "NoEffect" if state.connection == "Connected" else "NotConnected"
    return failed(state, seq, reason, now)


def errors_cleared(state: AppState, now: int) -> AppState:
    return replace(state, errors={c: e for c, e in state.errors.items() if e.shown_until > now})


# ---- derivation: pure, AppState -> what a card shows ------------------------------------------

def shown(state: AppState, cid: str) -> tuple[ControlState, bool, str | None]:
    real = state.home.states[cid]
    p = state.pending.get(cid)
    error = state.errors.get(cid)
    return (p.command.applied_to(real) if p else real), p is not None, error.reason if error else None


# ---- a tiny discrete-event runner ------------------------------------------------------------

class Run:
    def __init__(self, state: AppState):
        self.state = state
        self.queue: list[tuple[int, int, Callable[[AppState, int], AppState]]] = []
        self.order = 0
        self.trace: list[tuple[int, str, tuple]] = []

    def at(self, t: int, reducer: Callable[[AppState, int], AppState]):
        self.order += 1
        self.queue.append((t, self.order, reducer))

    def tap(self, t: int, command: Command):
        """What the app's run(command) does: reduce `sent`, then arm the timeout for that seq."""
        def go(state, now):
            seq = state.next_seq
            new = sent(state, command, now)
            if new.next_seq != state.next_seq:
                self.at(now + PENDING_TIMEOUT_MS, lambda s, n: self.with_clear(expired(s, seq, n), s, n))
            return self.with_clear(new, state, now)
        self.at(t, go)

    def fail(self, t: int, seq: int, reason: str):
        self.at(t, lambda s, n: self.with_clear(failed(s, seq, reason, n), s, n))

    def with_clear(self, new: AppState, old: AppState, now: int) -> AppState:
        """Whenever a reducer sets an error, the app arms one timer that clears it."""
        if any(old.errors.get(c) != e for c, e in new.errors.items()):
            self.at(now + ERROR_SHOWN_MS, lambda s, n: errors_cleared(s, n))
        return new

    def play(self, watch: str, until: int):
        while self.queue:
            self.queue.sort()
            t, _, reducer = self.queue[0]
            if t > until:
                break
            self.queue.pop(0)
            self.state = reducer(self.state, t)
            view = shown(self.state, watch)
            if not self.trace or self.trace[-1][2] != view:
                self.trace.append((t, watch, view))
        return self.trace


def off_home(*ids: str, **states: ControlState) -> Home:
    base = {cid: ControlState(on=False, brightness=0) for cid in ids}
    base.update(states)
    return Home(names={cid: cid for cid in base}, states=base)


def connected(home: Home) -> AppState:
    return loaded(AppState(), home)


def fmt(trace):
    lines = []
    for t, _, (s, is_pending, error) in trace:
        lines.append(f"    {t:6d} ms  on={s.on} brightness={s.brightness} activity={s.activity}"
                     f" pending={is_pending} error={error}")
    return "\n".join(lines)


results = []


def scenario(title, run, watch, until, check):
    trace = run.play(watch, until)
    ok = check(trace, run.state)
    results.append(ok)
    print(f"{'PASS' if ok else 'FAIL'}  {title}\n{fmt(trace)}")


ON = ControlState(on=True, brightness=100)

# A: state event before the result, both 2 ms after the call (probe.log case A)
r = Run(connected(off_home("hall")))
r.tap(0, Command("turn_on", ("hall",)))
r.at(2, lambda s, n: states_changed(s, {"hall": ON}))
r.at(2, lambda s, n: s)  # result success: changes nothing
scenario("A state before result", r, "hall", 10_000,
         lambda tr, st: tr[0][2][0].on and all(v[0].on for _, _, v in tr) and not st.pending)

# B: integration waits 1.5 s inside the call; event at 1505 ms, result right after (case B)
r = Run(connected(off_home("slow")))
r.tap(0, Command("turn_on", ("slow",)))
r.at(1505, lambda s, n: states_changed(s, {"slow": ON}))
scenario("B slow call, state shown from 0 ms, never flips back", r, "slow", 10_000,
         lambda tr, st: all(v[0].on for _, _, v in tr) and tr[-1][2] == (ON, False, None))

# B2: result after 2 ms, state 0.8 s later (case B2)
r = Run(connected(off_home("late")))
r.tap(0, Command("turn_on", ("late",)))
r.at(804, lambda s, n: states_changed(s, {"late": ON}))
scenario("B2 result first, state later", r, "late", 10_000,
         lambda tr, st: all(v[0].on for _, _, v in tr) and tr[-1][2] == (ON, False, None))

# C: success result, no state ever (case C: missing entity; also a device that ignores the command)
r = Run(connected(off_home("ghost")))
r.tap(0, Command("turn_on", ("ghost",)))
scenario("C success without effect: card returns after the timeout and says why", r, "ghost", 20_000,
         lambda tr, st: tr[0][2][0].on and any(v == (ControlState(on=False, brightness=0), False, "NoEffect")
                                              for _, _, v in tr) and tr[-1][2][2] is None)

# D: error result after 1 ms (cases D and E)
r = Run(connected(off_home("lamp")))
r.tap(0, Command("turn_on", ("lamp",)))
r.fail(1, 1, "Refused")
scenario("D refused: card returns at once and says why", r, "lamp", 20_000,
         lambda tr, st: tr[0][2][0].on and tr[1] == (1, "lamp", (ControlState(on=False, brightness=0), False, "Refused")))

# S: slider burst, ten commands 50 ms apart, HA echoes each value 120 ms later
r = Run(connected(off_home("dim")))
values = [10, 20, 30, 40, 50, 60, 70, 80, 90, 95]
for i, v in enumerate(values):
    r.tap(i * 50, Command("set_brightness", ("dim",), v))
    r.at(i * 50 + 120, lambda s, n, v=v: states_changed(s, {"dim": ControlState(on=True, brightness=v)}))
trace = r.play("dim", 10_000)
shown_values = [v[0].brightness for _, _, v in trace]
ok = shown_values == sorted(shown_values) and shown_values[-1] == 95 and not r.state.pending
results.append(ok)
print(f"{'PASS' if ok else 'FAIL'}  S slider burst never jumps back: shown {shown_values}")

# R: rounding, HA reports 49 for a requested 50
r = Run(connected(off_home("round")))
r.tap(0, Command("set_brightness", ("round",), 50))
r.at(30, lambda s, n: states_changed(s, {"round": ControlState(on=True, brightness=49)}))
scenario("R rounding within tolerance confirms", r, "round", 10_000,
         lambda tr, st: not st.pending and tr[-1][2][2] is None)

# V: an attribute-only event before the real change must not flip the card back
r = Run(connected(off_home("attr")))
r.tap(0, Command("turn_on", ("attr",)))
r.at(5, lambda s, n: states_changed(s, {"attr": ControlState(on=False, brightness=0)}))
r.at(300, lambda s, n: states_changed(s, {"attr": ON}))
scenario("V unrelated event keeps the optimistic state", r, "attr", 10_000,
         lambda tr, st: all(v[0].on for _, _, v in tr))

# L: connection lost while pending; HA did execute; reconnect snapshot reflects it
r = Run(connected(off_home("hall")))
r.tap(0, Command("turn_on", ("hall",)))
r.at(50, lambda s, n: connection_changed(s, "Reconnecting"))
r.at(1800, lambda s, n: loaded(s, off_home(hall=ON)))
scenario("L lost while pending, snapshot confirms: no error", r, "hall", 10_000,
         lambda tr, st: all(v[0].on for _, _, v in tr) and not st.errors)

# L2: connection lost while pending; HA did not execute; no reconnect within the timeout
r = Run(connected(off_home("hall")))
r.tap(0, Command("turn_on", ("hall",)))
r.at(50, lambda s, n: connection_changed(s, "Reconnecting"))
scenario("L2 lost while pending, no reconnect: returns with NotConnected", r, "hall", 4_999 + ERROR_SHOWN_MS,
         lambda tr, st: any(v[2] == "NotConnected" and v[0].on is False for _, _, v in tr))

# O: tap while reconnecting: shown at once, delivered after the reconnect, confirmed by the snapshot
r = Run(connection_changed(connected(off_home("hall")), "Reconnecting"))
r.tap(0, Command("turn_on", ("hall",)))
r.at(900, lambda s, n: loaded(s, off_home(hall=ON)))
scenario("O tap while reconnecting: effect at once, confirmed after reconnect", r, "hall", 10_000,
         lambda tr, st: all(v[0].on for _, _, v in tr) and not st.errors and not st.pending)

# O2: tap while the phone is offline: no optimistic flip, the reason shows at once
r = Run(connection_changed(connected(off_home("hall")), "Offline"))
r.tap(0, Command("turn_on", ("hall",)))
scenario("O2 tap while offline: says why at once", r, "hall", 1_000,
         lambda tr, st: tr[0] == (0, "hall", (ControlState(on=False, brightness=0), False, "NotConnected")))

# N: scene run; HA writes the activation time as its state (scene/entity.py)
r = Run(connected(off_home(scene=ControlState(last_run="2026-11-30T01:00:00"))))
r.tap(0, Command("run", ("scene",)))
r.at(15, lambda s, n: states_changed(s, {"scene": ControlState(last_run="2026-11-30T02:00:00")}))
scenario("N scene run confirmed by its new activation time", r, "scene", 10_000,
         lambda tr, st: not st.pending and not st.errors and tr[-1][2][1] is False)

# X: entity removed while away: the snapshot replaces, it does not merge
st = connected(off_home("a", "b"))
st = connection_changed(st, "Reconnecting")
st = loaded(st, off_home("a"))
ok = "b" not in st.home.states
results.append(ok)
print(f"{'PASS' if ok else 'FAIL'}  X snapshot after reconnect drops controls removed meanwhile")

# U: unavailable while pending ends the pending; the card shows unavailable, no extra error
r = Run(connected(off_home("u")))
r.tap(0, Command("turn_on", ("u",)))
r.at(40, lambda s, n: states_changed(s, {"u": ControlState(unavailable=True)}))
scenario("U unavailable while pending", r, "u", 10_000,
         lambda tr, st: tr[-1][2] == (ControlState(unavailable=True), False, None))

# ---- persistence: process death and cold start ------------------------------------------------

def grown_home(n: int) -> Home:
    rnd = random.Random(7)
    names, states = {}, {}
    for i in range(n):
        kind = rnd.choice(["light", "switch", "sensor", "binary", "cover", "climate"])
        cid = f"{kind}.control_{i:03d}"
        names[cid] = f"{kind.title()} {i} in a room with a forty character name"
        if kind == "light":
            states[cid] = ControlState(on=rnd.random() < 0.3, brightness=rnd.randint(1, 100))
        elif kind == "cover":
            states[cid] = ControlState(position=rnd.randint(0, 100))
        else:
            states[cid] = ControlState(on=rnd.random() < 0.5)
    return Home(names=names, states=states)


def encode(home: Home) -> str:
    return json.dumps({"names": home.names,
                       "states": {c: {k: v for k, v in s.__dict__.items() if v is not None}
                                  for c, s in home.states.items()}}, separators=(",", ":"))


def decode(text: str) -> Home:
    raw = json.loads(text)
    return Home(names=raw["names"], states={c: ControlState(**s) for c, s in raw["states"].items()})


for n in (150, 300):
    home = grown_home(n)
    before = AppState(home=home, connection="Connected", uses={"light.control_001": 3})
    text = encode(home)
    t0 = time.perf_counter()
    restored = AppState(home=decode(text), connection="Reconnecting", uses=before.uses)
    decode_ms = (time.perf_counter() - t0) * 1000
    same = all(shown(before, c)[0] == shown(restored, c)[0] for c in home.states)
    results.append(same)
    print(f"{'PASS' if same else 'FAIL'}  P cold start from the stored home shows the same cards "
          f"({n} controls, {len(text) / 1024:.0f} KiB, CPython decode {decode_ms:.1f} ms)")

# ---- cost of one reducer step on a grown home -------------------------------------------------
state = connected(grown_home(300))
t0 = time.perf_counter()
for i in range(1000):
    state = states_changed(state, {"sensor.control_010" if "sensor.control_010" in state.home.states
                                   else next(iter(state.home.states)): ControlState(on=i % 2 == 0)})
step_us = (time.perf_counter() - t0) * 1000
print(f"INFO  one states_changed step on 300 controls: {step_us:.0f} us in CPython (copy of the map)")

print(f"\n{sum(results)}/{len(results)} checks passed")
raise SystemExit(0 if all(results) else 1)
