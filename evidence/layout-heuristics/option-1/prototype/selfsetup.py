#!/usr/bin/env python3
"""Prototype of layout option 1: a deterministic rule pipeline with a fixed precedence table.

Reads registry fixtures exported from a Home Assistant instance (get_config, floor_registry_list,
area_registry_list, device_registry_list, entity_registry_list_for_display, get_states as JSON) and prints the generated layout. With --scenarios it also runs the
change-model checks (generated layout plus changes; new devices appear in place, removed ones vanish).

Stage A mirrors what :ha-client's HomeMapping.kt would do (Home Assistant terms end there).
Stage B mirrors :layout's SelfSetup (app terms only). Standard library only.
Usage: python3 -I selfsetup.py <fixture dir of one instance> [--scenarios]
"""

from __future__ import annotations

import json
import math
import re
import sys
import time
import unicodedata
from dataclasses import dataclass, field, replace
from pathlib import Path

# ----------------------------------------------------------------------------------------------
# Stage A: classification (HomeMapping.kt). Domain, device class, platform never leave this stage.
# ----------------------------------------------------------------------------------------------

CARD_BY_DOMAIN = {
    "light": "Light", "switch": "Switch", "input_boolean": "Switch", "climate": "Climate",
    "cover": "Cover", "valve": "Cover", "media_player": "Media", "scene": "Scene", "script": "Scene",
    "lock": "Lock", "camera": "Camera", "fan": "Generic", "vacuum": "Generic", "humidifier": "Generic",
    "water_heater": "Generic", "lawn_mower": "Generic", "siren": "Generic", "button": "Generic",
    "input_button": "Generic", "sensor": "Sensor", "binary_sensor": "Sensor",
}
DETECTOR_KINDS = {"door", "window", "garage_door", "opening", "motion", "occupancy", "presence",
                  "moisture", "smoke", "gas", "carbon_monoxide", "safety"}
COLOUR_MODES = {"hs", "xy", "rgb", "rgbw", "rgbww"}


@dataclass(frozen=True)
class Control:
    id: str
    device: str | None
    room: str | None          # the control's own area only
    name: str                 # its own name part ("" when it carries the device name)
    card_type: str
    kind: str | None
    capabilities: frozenset[str]
    auxiliary: str | None     # reason, or None
    includes: frozenset[str]
    members: frozenset[str]   # controls a scene sets (room inference only, never merging)
    named_after_device: bool


@dataclass(frozen=True)
class Device:
    id: str
    name: str
    user_named: bool
    model: str | None
    room: str | None          # effective area (own, else parent's)
    service: bool
    links: frozenset[tuple]   # identifiers and connections, for linked devices
    controls: tuple[str, ...]
    main: str | None


@dataclass(frozen=True)
class Room:
    id: str
    name: str
    level: int | None         # position of its floor in Home Assistant's floor order
    order: int                # position in Home Assistant's area order
    aliases: tuple[str, ...]
    sources: tuple[str, ...] = ()  # the area's temperature and humidity sources, shown in the room header


@dataclass(frozen=True)
class Home:
    language: str
    rooms: tuple[Room, ...]
    devices: dict[str, Device]
    controls: dict[str, Control]


TYPE_RANK = ["Lock", "Climate", "Cover", "Camera", "Media", "Light", "Switch", "Generic", "Scene",
             "Detector", "Sensor"]
KIND_RANK = ["door", "window", "garage_door", "opening", "motion", "occupancy", "presence", "smoke",
             "gas", "carbon_monoxide", "moisture", "temperature", "humidity", "carbon_dioxide", "pm25"]


def rank(control: Control) -> tuple:
    kind = KIND_RANK.index(control.kind) if control.kind in KIND_RANK else len(KIND_RANK)
    return (not control.named_after_device, TYPE_RANK.index(control.card_type), kind,
            -len(control.capabilities), control.id)


def classify(directory: Path) -> Home:
    def load(name, older_name):  # fixtures are named after the command that recorded them
        path = directory / f"{name}.json"
        return json.loads((path if path.exists() else directory / f"{older_name}.json").read_text())

    config, floors = load("get_config", "config"), load("floor_registry_list", "floors")
    areas, devices_json = load("area_registry_list", "areas"), load("device_registry_list", "devices")
    display = load("entity_registry_list_for_display", "entities-display")["entities"]
    states = load("get_states", "states")
    registry = {e["ei"]: e for e in display}
    floor_position = {f["floor_id"]: i for i, f in enumerate(floors)}
    rooms = tuple(Room(a["area_id"], a["name"], floor_position.get(a["floor_id"]), i, tuple(a.get("aliases", [])),
                       tuple(x for x in (a.get("temperature_entity_id"), a.get("humidity_entity_id")) if x))
                  for i, a in enumerate(areas))
    by_id = {d["id"]: d for d in devices_json}

    controls: dict[str, Control] = {}
    for state in states:
        entity_id, attributes = state["entity_id"], state["attributes"]
        domain = entity_id.split(".", 1)[0]
        entry = registry.get(entity_id, {})
        device_class = attributes.get("device_class")
        card_type = CARD_BY_DOMAIN.get(domain)
        if domain == "binary_sensor" and device_class in DETECTOR_KINDS:
            card_type = "Detector"
        auxiliary = None
        if entry.get("ec") is not None:
            auxiliary = "category"
        elif entry.get("hb"):
            auxiliary = "hidden"
        elif attributes.get("restored"):
            auxiliary = "restored"
        elif card_type is None:
            auxiliary = "domain"
        capabilities = set()
        modes = set(attributes.get("supported_color_modes") or [])
        features = attributes.get("supported_features") or 0
        if domain == "light":
            capabilities |= {"brightness"} if modes - {"onoff"} else set()
            capabilities |= {"colour"} if modes & COLOUR_MODES else set()
            capabilities |= {"colour_temperature"} if "color_temp" in modes else set()
        if domain in ("cover", "valve") and features & 4:
            capabilities.add("position")
        if domain == "cover" and features & 128:
            capabilities.add("tilt")
        if domain == "climate" and features & 1:
            capabilities.add("target_temperature")
        if domain == "media_player" and features & 4:
            capabilities.add("volume")
        includes = set()
        if entry.get("pl") == "group" or (domain == "group" and not entry):
            includes = set(attributes.get("entity_id") or [])
        if entry.get("pl") == "switch_as_x":
            includes = {e for e, r in registry.items() if e.startswith("switch.") and r.get("hb")
                        and r.get("di") == entry.get("di")}
        members = set(attributes.get("entity_id") or []) if domain == "scene" else set()
        name = entry.get("en", "") if entry else attributes.get("friendly_name", entity_id)
        if not entry.get("di"):
            name = name or attributes.get("friendly_name", entity_id)
        controls[entity_id] = Control(
            entity_id, entry.get("di"), entry.get("ai"), name, card_type or "Generic", device_class,
            frozenset(capabilities), auxiliary, frozenset(includes), frozenset(members),
            bool(entry.get("di")) and not entry.get("en"))

    devices: dict[str, Device] = {}
    for d in devices_json:
        if d.get("disabled_by"):
            continue
        parent = by_id.get(d.get("parent_device_id") or "")
        own = tuple(sorted(c.id for c in controls.values() if c.device == d["id"]))
        candidates = [controls[c] for c in own if controls[c].auxiliary is None]
        included = {i for c in candidates for i in c.includes}
        candidates = [c for c in candidates if c.id not in included]
        main = min(candidates, key=rank).id if candidates else None
        links = frozenset(tuple(x) for x in d.get("identifiers", []) + d.get("connections", []))
        devices[d["id"]] = Device(
            d["id"], (d.get("name_by_user") or d.get("name") or "").strip(), bool(d.get("name_by_user")),
            d.get("model"), d.get("area_id") or (parent or {}).get("area_id"), d.get("entry_type") == "service",
            links if not d.get("parent_device_id") else frozenset(), own, main)
    return Home(config.get("language", "en"), rooms, devices, controls)


# ----------------------------------------------------------------------------------------------
# Stage B: self-setup (:layout, SelfSetup.kt). App terms only.
# ----------------------------------------------------------------------------------------------

# Room words for name assignment, groups in "More" and the room proposal: (German name, English name, words).
ROOM_WORDS = [
    ("Wohnzimmer", "Living room", ["wohnzimmer", "wz", "stube", "living room", "livingroom", "lounge"]),
    ("Küche", "Kitchen", ["kuche", "kitchen"]),
    ("Esszimmer", "Dining room", ["esszimmer", "essbereich", "dining room", "dining"]),
    ("Schlafzimmer", "Bedroom", ["schlafzimmer", "sz", "bedroom"]),
    ("Kinderzimmer", "Kids room", ["kinderzimmer", "kizi", "kids room", "kidsroom", "nursery"]),
    ("Bad", "Bathroom", ["bad", "badezimmer", "bathroom", "bath"]),
    ("WC", "Toilet", ["wc", "gaste wc", "toilette", "toilet"]),
    ("Flur", "Hallway", ["flur", "diele", "hallway", "hall", "corridor"]),
    ("Treppenhaus", "Stairs", ["treppenhaus", "treppe", "stairs", "staircase"]),
    ("Arbeitszimmer", "Office", ["arbeitszimmer", "buro", "office", "study"]),
    ("Gästezimmer", "Guest room", ["gastezimmer", "guest room"]),
    ("Keller", "Basement", ["keller", "basement", "cellar"]),
    ("Waschküche", "Laundry", ["waschkuche", "hauswirtschaftsraum", "hwr", "laundry", "utility room"]),
    ("Dachboden", "Attic", ["dachboden", "attic"]),
    ("Garage", "Garage", ["garage"]),
    ("Garten", "Garden", ["garten", "garden"]),
    ("Terrasse", "Patio", ["terrasse", "terrace", "patio"]),
    ("Balkon", "Balcony", ["balkon", "balcony"]),
    ("Einfahrt", "Driveway", ["einfahrt", "driveway"]),
]
RETIRED = re.compile(r"\b(test|unused|deprecated|veraltet)\b|do not use|nicht (benutzen|verwenden)|^[\[(](alt|old)[\])]")
JUNK_PREFIX = re.compile(r"^(x_|zz_|z_|_+)", re.I)
HEX_ID = re.compile(r"(^|[^0-9a-z])(0x)?(?=[0-9a-f]*[0-9])[0-9a-f]{6,}($|[^0-9a-z])")
SENSOR_KINDS = {"temperature", "humidity", "carbon_dioxide", "pm25", "pm10", "volatile_organic_compounds", "aqi"}
ACTUATORS = {"Light", "Switch", "Climate", "Cover", "Media", "Scene", "Lock", "Generic"}
FAMILIES = ["lights", "climate", "covers", "media", "security", "scenes", "devices"]  # HA's area strategy order
SIZE = {"Camera": "Large", "Media": "Wide", "Climate": "Wide"}
FAVOURITE_SLOTS = 8
HALF_LIFE_DAYS = 14.0
FAVOURITE_MIN_SCORE = 2.0


def norm(text: str) -> str:
    text = unicodedata.normalize("NFKD", text.casefold())
    text = "".join(ch for ch in text if not unicodedata.combining(ch))
    return re.sub(r"(?<=[a-z])([aou])e", r"\1", text)


def tokens(text: str) -> list[str]:
    return [t for t in re.split(r"[^0-9a-z]+", norm(text)) if t]


def find_words(name: str, words: list[str]) -> list[int]:
    """Token positions where one of the words (a token sequence) starts; compounds count for words of 5+ letters."""
    toks, found = tokens(name), []
    for word in words:
        parts = word.split()
        for i in range(len(toks) - len(parts) + 1):
            window = toks[i:i + len(parts)]
            if window[:-1] == parts[:-1] and (window[-1] == parts[-1] or
                                             (len(parts[-1]) >= 5 and window[-1].startswith(parts[-1]))):
                found.append(i)
    return found


def room_words(room: Room) -> list[str]:
    words = [norm(room.name)] + [norm(a) for a in room.aliases]
    for _, _, synonyms in ROOM_WORDS:
        if norm(room.name) in synonyms:
            words += synonyms
    return sorted(set(words))


def trim(name: str, words: list[str]) -> str:
    """Drops a leading or trailing room word (glossary: Name)."""
    toks = re.split(r"(\s+|[-_:·]+)", name)
    plain = [t for t in toks if t.strip(" -_:·")]
    for word in sorted(words, key=len, reverse=True):
        n = len(word.split())
        if len(plain) > n and tokens(" ".join(plain[:n])) == word.split():
            rest = " ".join(plain[n:])
            return rest[:1].upper() + rest[1:]
        if len(plain) > n and tokens(" ".join(plain[-n:])) == word.split():
            return " ".join(plain[:-n])
    return name


@dataclass(frozen=True)
class Card:
    id: str                   # "device:<id>" or "control:<id>"
    main: str
    card_type: str
    kind: str | None
    name: str
    room: str
    group: str
    size: str
    generated_room: str
    full_name: str            # untrimmed, for favourites, where the room is not around the card


@dataclass(frozen=True)
class LayoutRoom:
    id: str
    name: str
    groups: tuple[tuple[str, tuple[Card, ...]], ...]
    hidden: str | None = None


@dataclass(frozen=True)
class Layout:
    rooms: tuple[LayoutRoom, ...]
    favourites: tuple[str, ...]
    left_out: dict[str, str]


def display_name(home: Home, device: Device | None, control: Control) -> tuple[str, bool]:
    """Returns the name and whether it is a real name (False: the app shows the card type's name)."""
    if device is None:
        raw = control.name
    elif control.id == device.main or control.named_after_device or not control.name:
        raw = device.name
    else:  # a control with its own area, carded apart from its device
        raw = control.name
    if device is not None and not device.user_named and raw == device.name:
        if HEX_ID.search(norm(raw)):
            fallback = control.name if control.name and not HEX_ID.search(norm(control.name)) else ""
            return (fallback, True) if fallback else (f"<{control.kind or control.card_type}>", False)
    return JUNK_PREFIX.sub("", raw).strip(), True


def generate(home: Home, uses: dict[str, float] | None = None, proposal: tuple[str, ...] = ()) -> Layout:
    """proposal: room words the user confirmed on the room proposal screen (only used without areas)."""
    uses = uses or {}
    left_out: dict[str, str] = {}
    cards: list[dict] = []

    header_sources = {x for r in home.rooms for x in r.sources}

    def add(card_id, control, device):
        name, real = display_name(home, device, control)
        if control.card_type == "Sensor" and control.id in header_sources:
            left_out[card_id] = "shown in the room header"
            return
        if real and RETIRED.search(norm(name)):
            left_out[card_id] = "retired name"
            return
        if control.card_type == "Sensor" and control.kind not in SENSOR_KINDS:
            left_out[card_id] = f"sensor kind {control.kind}"
            return
        cards.append({"id": card_id, "control": control, "device": device, "name": name})

    # 1. One card per device: its main control. Linked devices (same identifier or connection) share one.
    seen_links: dict[tuple, str] = {}
    for device in sorted(home.devices.values(), key=lambda d: d.id):
        if device.main is None:
            left_out[f"device:{device.id}"] = "no control"
            continue
        twin = next((seen_links[link] for link in device.links if link in seen_links), None)
        if twin is not None:
            left_out[f"device:{device.id}"] = f"linked to device:{twin}"
            continue
        for link in device.links:
            seen_links[link] = device.id
        main = home.controls[device.main]
        add(f"device:{device.id}", main, device)
        # A control placed in another area than its device in Home Assistant gets its own card there.
        for control_id in device.controls:
            control = home.controls[control_id]
            if control.auxiliary is None and control.id != main.id and control.room and control.room != (
                    main.room or device.room) and control.id not in main.includes:
                add(f"control:{control.id}", control, device)
    # 2. Controls without a device: helpers, groups, scenes, scripts, template entities.
    for control in sorted(home.controls.values(), key=lambda c: c.id):
        if control.device is None:
            if control.auxiliary:
                left_out[f"control:{control.id}"] = control.auxiliary
            else:
                add(f"control:{control.id}", control, None)

    # 3. Rooms: own area of the main control, else its device's, else common room of what it includes
    #    or sets, else by name, else "More".
    language = 0 if home.language.startswith("de") else 1
    all_rooms = list(home.rooms) or [Room(f"proposed:{entry[0]}", entry[language], None, i, ())
                                     for i, entry in enumerate(ROOM_WORDS) if entry[0] in proposal]
    words = {r.id: (room_words(r) if r in home.rooms else next(e[2] for e in ROOM_WORDS if
                                                                 f"proposed:{e[0]}" == r.id)) for r in all_rooms}

    def room_of_control(control_id: str) -> str | None:
        control = home.controls.get(control_id)
        if control is None:
            return None
        device = home.devices.get(control.device or "")
        return control.room or (device.room if device else None)

    def by_name(name: str) -> str | None:
        hits = {room_id for room_id, ws in words.items() if find_words(name, ws)}
        return hits.pop() if len(hits) == 1 else None

    def common_room(ids) -> str | None:
        found = {room_of_control(i) for i in ids}
        found.discard(None)
        return found.pop() if len(found) == 1 else None

    def named_room(card) -> str | None:
        device = card["device"]
        return by_name(card["name"]) or by_name(device.name if device else card["control"].name)

    # Pass 1: cards that include others (groups, wrappers) take their area, the common area of what they
    # include, or their name. Pass 2: every other card takes its area, the room of a card that includes it,
    # the common area of what it sets (scenes), its name, or "More".
    group_room: dict[str, str] = {}
    for card in cards:
        control = card["control"]
        if control.includes:
            room = room_of_control(control.id) or common_room(control.includes) or named_room(card)
            card["room"] = room or "more"
            for i in control.includes:
                group_room.setdefault(i, card["room"])
    for card in cards:
        control = card["control"]
        if not control.includes:
            room = room_of_control(control.id) or group_room.get(control.id) or common_room(control.members)
            card["room"] = room or named_room(card) or "more"
    # Pass 3: a scene still in "More" joins a room only if everything it sets ended up in that room.
    placed = {c["control"].id: c["room"] for c in cards}
    for card in cards:
        if card["room"] == "more" and card["control"].members:
            found = {placed.get(m) or group_room.get(m) or room_of_control(m) or "more"
                     for m in card["control"].members}
            if len(found) == 1 and found != {"more"}:
                card["room"] = found.pop()

    # 4. Duplicates merge: a group or wrapper absorbs the cards it includes when they share its room;
    #    a group whose generated members sit in other rooms is left out, and its members stay.
    by_main = {c["control"].id: c for c in cards}
    for card in [c for c in cards if c["control"].includes]:
        members = [by_main[i] for i in card["control"].includes if i in by_main]
        if any(m["room"] != card["room"] for m in members):
            left_out[card["id"]] = "group spans rooms"
            cards.remove(card)
            continue
        for member in members:
            left_out[member["id"]] = f"included in {card['id']}"
            cards.remove(member)

    # 5. Groups inside a room by family; in "More", first by room word found in the name.
    def family(card_type: str, kind: str | None) -> str:
        return {"Light": "lights", "Climate": "climate", "Cover": "covers", "Media": "media", "Lock": "security",
                "Camera": "security", "Detector": "security", "Scene": "scenes"}.get(
            card_type, "climate" if card_type == "Sensor" else "devices")

    built: list[Card] = []
    for card in cards:
        control = card["control"]
        name, group = card["name"], family(control.card_type, control.kind)
        if card["room"] == "more":
            hits = [(min(find_words(name, ws)), entry) for entry in ROOM_WORDS for ws in [entry[2]]
                    if find_words(name, ws)]
            if hits:
                entry = min(hits)[1]
                group = f"word:{entry[language]}"
                name = trim(name, entry[2])
        else:
            name = trim(name, words[card["room"]])
        built.append(Card(card["id"], control.id, control.card_type, control.kind, name, card["room"], group,
                          SIZE.get(control.card_type, "Small"), card["room"], card["name"]))

    # 6. Order: rooms by floor order, then use (log2 buckets, so small differences never reorder),
    #    then Home Assistant's area order; "More" last. Cards by name within their group.
    def room_use(room_id: str) -> float:
        return sum(uses.get(c.id, 0.0) for c in built if c.room == room_id)

    def collate(text: str):
        return [int(t) if t.isdigit() else t for t in re.split(r"(\d+)", norm(text))]

    layout_rooms = []
    ordered = sorted(all_rooms, key=lambda r: (r.level is None, r.level or 0,
                                                -math.floor(math.log2(1 + room_use(r.id))), r.order))
    for room in ordered + [Room("more", "More", None, 10 ** 6, ())]:
        mine = [c for c in built if c.room == room.id]
        if not mine and room.id == "more":
            continue
        groups = []
        keys = sorted({c.group for c in mine}, key=lambda g: (not g.startswith("word:"), FAMILIES.index(g)
                                                              if g in FAMILIES else 0, g))
        for g in keys:
            groups.append((g, tuple(sorted((c for c in mine if c.group == g), key=lambda c: collate(c.name)))))
        hidden = None if any(c.card_type in ACTUATORS for c in mine) else "no control"
        layout_rooms.append(LayoutRoom(room.id, room.name, tuple(groups), hidden))

    # 7. Favourites before any use: per room in order, its best candidate, round robin.
    favourites = []
    pick = ["Scene", "Light", "Cover", "Climate", "Media", "Switch"]
    used = sorted((c for c in built if uses.get(c.id, 0.0) >= FAVOURITE_MIN_SCORE), key=lambda c: -uses[c.id])
    favourites += [c.id for c in used][:FAVOURITE_SLOTS]
    queues = [[c for g in r.groups for c in g[1] if c.card_type in pick] for r in layout_rooms if not r.hidden]
    queues = [sorted(q, key=lambda c: (pick.index(c.card_type), collate(c.name))) for q in queues]
    while len(favourites) < FAVOURITE_SLOTS and any(queues):
        for q in queues:
            while q and q[0].id in favourites:
                q.pop(0)
            if q and len(favourites) < FAVOURITE_SLOTS:
                favourites.append(q.pop(0).id)
    return Layout(tuple(layout_rooms), tuple(favourites), left_out)


# ----------------------------------------------------------------------------------------------
# Changes (LayoutChange) and their application. Keys make the stored list a compacted log.
# ----------------------------------------------------------------------------------------------

@dataclass(frozen=True)
class Change:
    verb: str                 # move, resize, hide, show, rename, add_card, create_room, pin, unpin
    target: str               # card id, room id or group id
    value: str | None = None  # size, name
    room: str | None = None   # move, add_card: destination room
    after: str | None = None  # move, add_card, create_room, pin: the anchor it follows (None: first)
    was: str | None = None    # move to another room: the generated room it overrode

    def key(self):
        return ("pin" if self.verb in ("pin", "unpin") else "visibility" if self.verb in ("hide", "show")
                else self.verb, self.target)


def record(changes: list[Change], change: Change) -> list[Change]:
    """Adds a change, replacing the one with the same key; a show of a generated-visible target cancels."""
    kept = [c for c in changes if c.key() != change.key()]
    return kept + [change]


def apply(home: Home, generated: Layout, changes: list[Change]) -> Layout:
    rooms = {r.id: [r.name, [list(g) for g in r.groups], r.hidden] for r in generated.rooms}
    order = [r.id for r in generated.rooms]
    cards = {c.id: c for r in generated.rooms for g in r.groups for c in g[1]}
    favourites = list(generated.favourites)

    def locate(card_id):
        for room_id, (_, groups, _) in rooms.items():
            for g in groups:
                for i, c in enumerate(g[1]):
                    if c.id == card_id:
                        return room_id, g, i
        return None

    for change in changes:
        if change.verb == "create_room" and change.target not in rooms:
            rooms[change.target] = [change.value, [], None]
            order.insert(order.index(change.after) + 1 if change.after in order else 0, change.target)
        elif change.verb == "add_card" and change.target.removeprefix("control:") in home.controls:
            control = home.controls[change.target.removeprefix("control:")]
            cards[change.target] = Card(change.target, control.id, control.card_type, control.kind,
                                        control.name, change.room, "added", "Small", change.room, control.name)
            if change.room in rooms:
                rooms[change.room][1].append(["added", (cards[change.target],)])
        elif change.verb == "move" and change.target in cards and change.room in rooms:
            card = cards[change.target]
            if change.was is not None and card.generated_room != change.was:
                continue  # Home Assistant moved the device since: its new area wins
            spot = locate(change.target)
            if spot is None:
                continue
            _, group, i = spot
            card = group[1][i]
            group[1] = group[1][:i] + group[1][i + 1:]
            destination = rooms[change.room][1]
            target_group = next((g for g in destination for c in g[1] if c.id == change.after), None)
            if target_group is None:
                target_group = next((g for g in destination if g[0] == card.group), None)
            if target_group is None:
                target_group = [card.group, ()]
                destination.append(target_group)
            items = list(target_group[1])
            at = next((k + 1 for k, c in enumerate(items) if c.id == change.after), None)
            if at is None:  # anchor gone: keep the generated position
                at = next((k for k, c in enumerate(items) if c.name > card.name), len(items)) if change.after else 0
            items.insert(at, replace(card, room=change.room))
            target_group[1] = tuple(items)
        elif change.verb == "hide" and change.target in rooms:
            rooms[change.target][2] = "hidden"
        elif change.verb == "show" and change.target in rooms:
            rooms[change.target][2] = None
        elif change.verb in ("hide", "rename", "resize") and change.target in cards:
            spot = locate(change.target)
            if spot:
                _, group, i = spot
                items = list(group[1])
                if change.verb == "hide":
                    items.pop(i)
                else:
                    items[i] = replace(items[i], **({"name": change.value} if change.verb == "rename"
                                                     else {"size": change.value}))
                group[1] = tuple(items)
        elif change.verb == "rename" and change.target in rooms:
            rooms[change.target][0] = change.value
        elif change.verb in ("pin", "unpin") and change.target in cards:
            favourites = [f for f in favourites if f != change.target]
            if change.verb == "pin":
                pinned = [c.target for c in changes if c.verb == "pin" and c.target in cards]
                favourites.insert(pinned.index(change.target), change.target)
    favourites = favourites[:FAVOURITE_SLOTS]
    result = tuple(LayoutRoom(i, rooms[i][0], tuple((g, tuple(c)) for g, c in rooms[i][1] if c), rooms[i][2])
                   for i in order)
    return Layout(result, tuple(favourites), generated.left_out)


# ----------------------------------------------------------------------------------------------
# Output and scenarios
# ----------------------------------------------------------------------------------------------

def show(layout: Layout, home: Home) -> str:
    lines = []
    names = {c.id: c.full_name for r in layout.rooms for g in r.groups for c in g[1]}
    lines.append("Favourites: " + " · ".join(names.get(f, f) for f in layout.favourites))
    for room in layout.rooms:
        count = sum(len(g[1]) for g in room.groups)
        lines.append(f"Room {room.name} [{room.id}] {count} cards" + (f" (left out: {room.hidden})" if room.hidden else ""))
        for g, cs in room.groups:
            lines.append(f"  {g.removeprefix('word:')}: " + ", ".join(f"{c.name} ({c.card_type}{'/' + c.size if c.size != 'Small' else ''})" for c in cs))
    reasons: dict[str, int] = {}
    for reason in layout.left_out.values():
        reason = reason.split(" device:")[0].split(" control:")[0]
        reasons[reason] = reasons.get(reason, 0) + 1
    lines.append("Left out (cards not generated): " + ", ".join(f"{k} {v}" for k, v in sorted(reasons.items())))
    aux: dict[str, int] = {}
    for c in home.controls.values():
        if c.auxiliary:
            aux[c.auxiliary] = aux.get(c.auxiliary, 0) + 1
    lines.append("Auxiliary controls: " + ", ".join(f"{k} {v}" for k, v in sorted(aux.items())))
    return "\n".join(lines)


def propose(home: Home) -> list[tuple[str, int]]:
    """Room words found in at least two card names, most cards first; only offered when there are no areas."""
    more = next((r for r in generate(home).rooms if r.id == "more"), None)
    found = [(g.removeprefix("word:"), len(cs)) for g, cs in (more.groups if more else ()) if g.startswith("word:")]
    language = 0 if home.language.startswith("de") else 1
    canonical = {e[language]: e[0] for e in ROOM_WORDS}
    return sorted(((canonical[w], n) for w, n in found if n >= 2), key=lambda x: (-x[1], x[0]))


def cards_of(layout: Layout, room: str) -> list[str]:
    return [c.id for r in layout.rooms if r.id == room for g in r.groups for c in g[1]]


def scenarios(directory: Path, home: Home) -> list[str]:
    out = []

    def check(label, ok):
        out.append(f"{'ok  ' if ok else 'FAIL'} {label}")

    generated = generate(home)
    room = next(r for r in generated.rooms if not r.hidden and r.id != "more")
    ids = list(max((g[1] for g in room.groups), key=len))
    ids = [c.id for c in ids]
    first, last = ids[0], ids[-1]
    # A move is stored relative to an anchor; the rest keeps its generated order.
    changes = record([], Change("move", last, room=room.id, after=None))
    changes = record(changes, Change("rename", first, value="Lieblingslicht"))
    changes = record(changes, Change("resize", first, value="Wide"))
    changes = record(changes, Change("pin", first))
    changes = record(changes, Change("create_room", "created:1", value="Gästezimmer", after=room.id))
    more = [c for r in generated.rooms if r.id == "more" for g in r.groups for c in g[1]]
    if more:
        changes = record(changes, Change("move", more[0].id, room="created:1", was="more"))
    changes = record(changes, Change("move", first, room=room.id, after=ids[1]))   # second move replaces the first
    after = apply(home, generated, changes)
    got = [c.id for r in after.rooms if r.id == room.id for g in r.groups for c in g[1] if c.id in ids]
    check(f"moved card first in its group in {room.name}; second move of the same card replaced the first ({len(changes)} changes stored)",
          got[0] == last and sum(1 for c in changes if c.target == first and c.verb == "move") == 1)
    check("moved card follows its anchor", got.index(first) == got.index(ids[1]) + 1)
    check("rename, resize and pin applied", any(c.name == "Lieblingslicht" and c.size == "Wide"
                                                for r in after.rooms for g in r.groups for c in g[1])
          and after.favourites[0] == first)
    if more:
        check("card moved from More into a created room", cards_of(after, "created:1") == [more[0].id])

    # A new device in that area: appears in place, nothing stored for it.
    new_device = Device("new-device", "Leselampe", False, None, room.id, False, frozenset(), ("light.leselampe",),
                        "light.leselampe")
    new_control = Control("light.leselampe", "new-device", None, "", "Light", None, frozenset({"brightness"}), None,
                          frozenset(), frozenset(), True)
    grown_home = replace(home, devices={**home.devices, "new-device": new_device},
                         controls={**home.controls, "light.leselampe": new_control})
    after2 = apply(grown_home, generate(grown_home), changes)
    got2 = cards_of(after2, room.id)
    check(f"new device appears in {room.name} without a stored change", "device:new-device" in got2)
    check("stored order of the other cards is unchanged",
          [c for c in got2 if c != "device:new-device"] == cards_of(after, room.id))

    # The anchor's device removed: the moved card keeps its generated position, nothing breaks.
    anchor_device = ids[1].removeprefix("device:")
    if anchor_device in home.devices:
        shrunk = replace(home, devices={k: v for k, v in home.devices.items() if k != anchor_device})
        after3 = apply(shrunk, generate(shrunk), changes)
        got3 = cards_of(after3, room.id)
        check("removed device vanishes; its changes lie inert", ids[1] not in got3 and first in got3)

    # Home Assistant moves a card's device to another area after the user moved it in the app: HA wins.
    if more:
        moved_device = more[0].id.removeprefix("device:")
        if moved_device in home.devices:
            fixed = replace(home, devices={**home.devices, moved_device: replace(home.devices[moved_device], room=room.id)})
            after4 = apply(fixed, generate(fixed), changes)
            check("device given an area in Home Assistant leaves the app's room for its area",
                  more[0].id in cards_of(after4, room.id) and more[0].id not in cards_of(after4, "created:1"))

    # Reset of one room drops the changes that target its cards or the room.
    in_room = set(ids)
    reset = [c for c in changes if c.target not in in_room and c.room != room.id and c.target != room.id]
    check("reset of the room restores its generated order",
          cards_of(apply(home, generated, reset), room.id) == cards_of(generated, room.id))

    # Without any areas: rooms proposed from device names, confirmed once (stored as one change).
    bare = replace(home, rooms=(), controls={k: replace(c, room=None) for k, c in home.controls.items()},
                   devices={k: replace(d, room=None) for k, d in home.devices.items()})
    proposal = propose(bare)
    confirmed = generate(bare, proposal=tuple(w for w, _ in proposal))
    total = sum(len(g[1]) for r in confirmed.rooms for g in r.groups)
    in_more = sum(len(g[1]) for r in confirmed.rooms if r.id == "more" for g in r.groups)
    language = 0 if home.language.startswith("de") else 1
    shown = {e[0]: e[language] for e in ROOM_WORDS}
    out.append("     without areas, proposed rooms: " + ", ".join(f"{shown[w]} ({n})" for w, n in proposal))
    for room in confirmed.rooms:
        out.append(f"       {room.name}: " + ", ".join(c.name for g in room.groups for c in g[1]))
    check(f"without areas: {len(proposal)} rooms proposed; after confirming, {total - in_more} of {total} cards "
          f"sit in proposed rooms, {in_more} in More", bool(proposal) and in_more < total)

    # Determinism and cost.
    start = time.perf_counter()
    for _ in range(20):
        again = generate(home)
    elapsed = (time.perf_counter() - start) / 20 * 1000
    check(f"generation is deterministic (same input, same output); {elapsed:.1f} ms per run in CPython", again == generated)
    stored = json.dumps([c.__dict__ for c in changes], ensure_ascii=False)
    out.append(f"     stored changes: {len(changes)} entries, {len(stored.encode())} bytes as JSON")
    return out


def main():
    directory = Path(sys.argv[1])
    home = classify(directory)
    layout = generate(home)
    print(f"== {directory.name}: {len(home.controls)} controls, {len(home.devices)} devices, {len(home.rooms)} areas")
    print(show(layout, home))
    if "--scenarios" in sys.argv:
        print("\n".join(scenarios(directory, home)))


if __name__ == "__main__":
    main()
