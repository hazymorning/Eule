"""Prototype of layout option 3: Home Assistant's own generation rules plus what the brief adds.

Usage: python3 -I selfsetup.py <fixture dir> [--proposal confirm|skip] [--scenarios]
Reads only registry/state fixtures; no network.
"""

import json
import re
import sys
import time
import unicodedata
from collections import defaultdict
from dataclasses import dataclass, field, replace

# ---------------------------------------------------------------------------
# 1. Boundary mapping (what :ha-client would do in HomeMapping.kt)
# ---------------------------------------------------------------------------

# Frontend generate-lovelace-config.ts HIDE_DOMAIN + ASSIST_ENTITIES, plus domains the brief leaves out.
NEVER_GENERATED_DOMAINS = {
    "ai_task", "automation", "configurator", "device_tracker", "event", "geo_location", "notify",
    "persistent_notification", "sun", "tag", "todo", "zone", "assist_satellite", "conversation", "stt", "tts",
    # beyond the frontend list: not daily controls in this app
    "update", "person", "image", "calendar", "wake_word", "text", "date", "time", "datetime",
    "input_text", "input_datetime", "event",
}
# Frontend HIDE_PLATFORM and OTHER_DEVICES_FILTERS.hidden_platform
NEVER_GENERATED_PLATFORMS = {"backup", "mobile_app", "hassio", "automation", "zone", "person"}

DETECTOR_KINDS = {"door", "window", "garage_door", "opening", "motion", "occupancy", "presence", "moisture",
                  "smoke", "gas", "carbon_monoxide", "safety", "tamper", "sound", "vibration", "lock"}
TECHNICAL_SENSOR_KINDS = {"power", "energy", "voltage", "current", "apparent_power", "reactive_power",
                          "power_factor", "frequency", "battery", "signal_strength", "data_rate", "data_size",
                          "timestamp", "duration", "monetary", None}
ROOM_READING_KINDS = {"temperature", "humidity"}

LIGHT_COLOUR_MODES = {"hs", "xy", "rgb", "rgbw", "rgbww"}


@dataclass
class Control:
    id: str                     # opaque outside :ha-client (here: entity_id)
    device: str | None
    room: str | None            # the entity's own area, if any
    card_type: str
    kind: str | None
    capabilities: frozenset
    includes: tuple
    is_auxiliary: bool
    is_main_feature: bool       # HA: has_entity_name and name None ("main feature of its device")
    name: str | None            # the control's own name (registry name or original name)
    is_user_named: bool
    priority: int
    unavailable: bool


@dataclass
class Device:
    id: str
    name: str
    is_user_named: bool
    room: str | None            # effective area: own, else parent's (frontend getDeviceAreaId)
    parent: str | None
    model: str | None
    manufacturer: str | None
    is_service: bool


@dataclass
class Room:
    id: str
    name: str
    level: str | None
    aliases: tuple
    temperature: str | None
    humidity: str | None


@dataclass
class Level:
    id: str
    name: str
    number: int | None
    created_at: str = ""


@dataclass
class Home:
    levels: list
    rooms: list
    devices: dict
    controls: dict
    language: str


DOMAIN_PRIORITY = {
    "lock": 100, "climate": 95, "water_heater": 94, "cover": 90, "valve": 88, "light": 85, "fan": 80,
    "humidifier": 79, "media_player": 78, "vacuum": 77, "lawn_mower": 76, "alarm_control_panel": 75,
    "camera": 70, "switch": 60, "input_boolean": 59, "siren": 55, "remote": 50, "scene": 45, "script": 44,
    "select": 30, "input_select": 30, "number": 29, "input_number": 29, "button": 20, "input_button": 20,
    "counter": 12, "timer": 12, "binary_sensor": 15, "sensor": 10,
}
SENSOR_KIND_PRIORITY = {"temperature": 10, "humidity": 9, "carbon_dioxide": 8, "pm25": 7, "illuminance": 6,
                        "enum": 5, "atmospheric_pressure": 4}


def card_type_of(domain, attrs):
    features = attrs.get("supported_features", 0) or 0
    if domain == "light":
        return "Light"
    if domain in ("switch", "input_boolean"):
        return "Switch"
    if domain == "climate":
        return "Climate" if features & (1 | 2) else "Generic"      # ClimateEntityFeature.TARGET_TEMPERATURE(_RANGE)
    if domain == "water_heater":
        return "Climate" if features & 1 else "Generic"
    if domain in ("cover", "valve"):
        return "Cover"
    if domain == "media_player":
        return "Media"
    if domain in ("scene", "script"):
        return "Scene"
    if domain == "sensor":
        return "Sensor"
    if domain == "binary_sensor":
        return "Detector"
    if domain == "lock":
        return "Lock"
    if domain == "camera":
        return "Camera"
    return "Generic"


def capabilities_of(domain, attrs):
    caps = set()
    features = attrs.get("supported_features", 0) or 0
    if domain == "light":
        modes = set(attrs.get("supported_color_modes") or [])
        if modes - {"onoff"}:
            caps.add("dim")
        if modes & LIGHT_COLOUR_MODES:
            caps.add("colour")
        if "color_temp" in modes:
            caps.add("colour_temperature")
    if domain == "cover":
        if features & 4:
            caps.add("position")
        if features & (16 | 32 | 128):
            caps.add("tilt")
    if domain == "valve" and features & 4:
        caps.add("position")
    return frozenset(caps)


def map_home(fixture_dir):
    def load(name):
        with open(f"{fixture_dir}/{name}.json", encoding="utf-8") as f:
            return json.load(f)

    config = load("get_config")
    floors = load("floor_registry_list")
    areas = load("area_registry_list")
    device_entries = load("device_registry_list")
    entity_entries = {e["entity_id"]: e for e in load("entity_registry_list")}
    states = {s["entity_id"]: s for s in load("get_states")}

    levels = [Level(f["floor_id"], f["name"], f["level"], f.get("created_at", "")) for f in floors]
    rooms = [Room(a["area_id"], a["name"], a["floor_id"], tuple(a.get("aliases") or ()),
                  a.get("temperature_entity_id"), a.get("humidity_entity_id")) for a in areas]
    raw_devices = {d["id"]: d for d in device_entries if not d.get("disabled_by")}
    devices = {}
    for d in raw_devices.values():
        parent = d.get("parent_device_id")
        room = d.get("area_id") or (raw_devices.get(parent, {}).get("area_id") if parent else None)
        devices[d["id"]] = Device(d["id"], (d.get("name_by_user") or d.get("name") or "").strip(),
                                  bool(d.get("name_by_user")), room, parent, d.get("model"),
                                  d.get("manufacturer"), d.get("entry_type") == "service")
    controls = {}
    for entity_id, state in states.items():
        domain = entity_id.split(".")[0]
        entry = entity_entries.get(entity_id)
        if entry and entry.get("disabled_by"):
            continue
        attrs = state.get("attributes", {})
        device = entry.get("device_id") if entry else None
        if device and device not in devices:
            continue
        platform = entry.get("platform") if entry else None
        aux = bool(entry and (entry.get("entity_category") or entry.get("hidden_by")))
        aux = aux or domain in NEVER_GENERATED_DOMAINS or platform in NEVER_GENERATED_PLATFORMS
        kind = attrs.get("device_class")
        if domain == "sensor" and kind is None and attrs.get("options"):
            kind = "enum"
        if domain == "switch" and kind is None:
            kind = "switch"
        includes = ()
        if domain == "group" or platform == "group":
            includes = tuple(attrs.get("entity_id") or ())
        own_name = (entry.get("name") or entry.get("original_name")) if entry else attrs.get("friendly_name")
        main_feature = bool(entry and entry.get("has_entity_name", True) and entry.get("original_name") is None
                            and entry.get("name") is None and device)
        priority = DOMAIN_PRIORITY.get(domain, 1)
        if domain == "binary_sensor" and kind in DETECTOR_KINDS:
            priority += 3
        if domain == "sensor":
            priority += SENSOR_KIND_PRIORITY.get(kind, 0) / 100
        card_type = card_type_of(domain, attrs)
        if domain == "weather":
            card_type = "Weather"
        if domain == "group":
            aux = True       # old-style groups only inform Includes
        controls[entity_id] = Control(
            entity_id, device, entry.get("area_id") if entry else None, card_type, kind,
            capabilities_of(domain, attrs), includes, aux, main_feature, own_name,
            bool(entry and entry.get("name")), priority, state["state"] == "unavailable")
    return Home(levels, rooms, devices, controls, config.get("language", "en"))


# ---------------------------------------------------------------------------
# 2. Names: normalisation, room terms, matching
# ---------------------------------------------------------------------------

ROOM_LEXICON = {
    # class: (display de, display en, terms)
    "living": ("Wohnzimmer", "Living Room", ["wohnzimmer", "wz", "stube", "living", "livingroom", "lounge"]),
    "kitchen": ("Küche", "Kitchen", ["kueche", "kuche", "kitchen", "kuechenzeile"]),
    "dining": ("Esszimmer", "Dining Room", ["esszimmer", "essbereich", "dining", "diningroom"]),
    "bedroom": ("Schlafzimmer", "Bedroom", ["schlafzimmer", "sz", "schlafraum", "bedroom", "masterbedroom"]),
    "kids": ("Kinderzimmer", "Kids Room", ["kinderzimmer", "kizi", "kidsroom", "kids", "nursery", "kinder"]),
    "bath": ("Bad", "Bathroom", ["bad", "badezimmer", "bathroom", "bath", "wc", "gaestewc", "dusche", "shower"]),
    "hallway": ("Flur", "Hallway", ["flur", "diele", "korridor", "hallway", "hall", "eingang", "entrance",
                                    "foyer"]),
    "stairs": ("Treppenhaus", "Stairs", ["treppenhaus", "treppe", "stairs", "staircase", "stairway"]),
    "office": ("Arbeitszimmer", "Office", ["arbeitszimmer", "buero", "office", "study"]),
    "basement": ("Keller", "Basement", ["keller", "kellerraum", "basement", "cellar"]),
    "utility": ("Hauswirtschaftsraum", "Utility Room", ["hauswirtschaftsraum", "hwr", "waschkueche",
                                                        "utility", "utilityroom", "laundry"]),
    "garage": ("Garage", "Garage", ["garage", "carport"]),
    "garden": ("Garten", "Garden", ["garten", "garden", "yard"]),
    "terrace": ("Terrasse", "Terrace", ["terrasse", "terrace", "patio"]),
    "balcony": ("Balkon", "Balcony", ["balkon", "balcony"]),
    "guest": ("Gästezimmer", "Guest Room", ["gaestezimmer", "guestroom", "guest"]),
    "attic": ("Dachboden", "Attic", ["dachboden", "speicher", "attic", "loft"]),
}
JUNK_TOKENS = {"test", "testing", "dummy", "unused", "deprecated", "kaputt", "defekt", "broken", "alt", "old"}
JUNK_PHRASES = ["do not use", "nicht benutzen", "nicht verwenden"]
SORT_PREFIX = re.compile(r"^(x|z+|_+|\d{1,2})[_\-]+", re.IGNORECASE)
MACHINE_TOKEN = re.compile(r"^(0x[0-9a-f]{6,}|[0-9a-f]{6,})$")


def is_machine_name(name):
    """A name made by an integration from an address: 0x84fd27fffe6d1a2e, shellyplus1pm-a8032ab12cd4."""
    return any(MACHINE_TOKEN.match(t) and sum(ch.isdigit() for ch in t) >= 2
               for t in re.split(r"[^0-9a-zA-Z]+", name.lower()) if t)


def fold(text):
    text = text.lower().replace("ß", "ss").replace("ä", "ae").replace("ö", "oe").replace("ü", "ue")
    return unicodedata.normalize("NFKD", text).encode("ascii", "ignore").decode()


def tokens(text):
    text = re.sub(r"([a-z])([A-Z])", r"\1 \2", text)
    parts = [p for p in re.split(r"[^a-z0-9]+", fold(text)) if p]
    pairs = [a + b for a, b in zip(parts, parts[1:])]
    return parts, pairs


def edit_distance_1(a, b):
    if abs(len(a) - len(b)) > 1:
        return False
    if len(a) == len(b):
        diffs = [i for i in range(len(a)) if a[i] != b[i]]
        return len(diffs) == 1 or (len(diffs) == 2 and diffs[1] == diffs[0] + 1
                                   and a[diffs[0]] == b[diffs[1]] and a[diffs[1]] == b[diffs[0]])
    short, long_ = (a, b) if len(a) < len(b) else (b, a)
    return any(long_[:i] + long_[i + 1:] == short for i in range(len(long_)))


def term_score(token, term):
    if token == term:
        return 1.0
    if len(term) >= 4 and token.startswith(term) and len(token) - len(term) >= 3:
        return 0.9          # German compound with the room first: Kellerfenster, Kuechenlicht
    if len(term) >= 6 and token.endswith(term):
        return 0.85         # compound with the room last: Elternschlafzimmer
    if len(term) >= 5 and len(token) >= 5 and edit_distance_1(token, term):
        return 0.8          # typo: Livng, Bedrom
    return 0.0


def class_of(name):
    words, pairs = tokens(name)
    best = None
    for cls, (_, _, terms) in ROOM_LEXICON.items():
        for t in terms:
            for w in words + pairs:
                s = term_score(w, t)
                if s >= 1.0 and (best is None or s > best[1]):
                    best = (cls, s)
    return best[0] if best else None


def match_room(name, room_terms):
    """room_terms: list of (room id, set of terms). Returns (room id, score, position) or None."""
    words, pairs = tokens(name)
    candidates = []
    for room_id, terms in room_terms:
        best = (0.0, 99)
        for pos, w in enumerate(words):
            for t in terms:
                s = term_score(w, t)
                if s > best[0]:
                    best = (s, pos)
        for pos, w in enumerate(pairs):
            for t in terms:
                if w == t and 1.0 > best[0] - 0.01:
                    best = (1.0, pos)
        if best[0] > 0:
            candidates.append((room_id, best[0], best[1]))
    if not candidates:
        return None
    candidates.sort(key=lambda c: (-c[1], c[2]))
    return candidates[0]


def is_junk(name):
    folded = fold(name)
    words, _ = tokens(name)
    return any(p in folded for p in JUNK_PHRASES) or bool(set(words) & JUNK_TOKENS)


def display_name(name, room_name_terms):
    """Trim the room's name where it leads or ends the name; empty if nothing else is left."""
    name = SORT_PREFIX.sub("", name).strip()
    words = name.split()
    if not words or not room_name_terms:
        return name
    for n in (2, 1):
        if len(words) >= n and fold("".join(words[:n])) in room_name_terms:
            return " ".join(words[n:])
        if len(words) >= n and fold("".join(words[-n:])) in room_name_terms:
            return " ".join(words[:-n])
    return name


# ---------------------------------------------------------------------------
# 3. Self-setup
# ---------------------------------------------------------------------------

@dataclass
class Card:
    key: str
    main: str
    controls: list
    card_type: str
    kind: str | None
    name: str
    room: str | None = None
    placed_by: str = ""
    hidden_reason: str | None = None
    unavailable: bool = False
    size: str = "Small"
    group: str = ""


FAMILY = {"Light": "light", "Scene": "scene", "Climate": "climate", "Media": "media", "Lock": "safety",
          "Camera": "safety", "Detector": "safety", "Cover": "cover", "Switch": "other", "Generic": "other",
          "Sensor": "other"}
FAMILY_ORDER = ["light", "scene", "climate", "cover", "media", "other", "safety"]
CONTROLLABLE = {"Light", "Switch", "Climate", "Cover", "Media", "Scene", "Lock", "Generic"}
GROUPING_MIN_CARDS = 7
PROPOSAL_COVERAGE = 0.5
MORE = "more"


def pick_main(controls):
    eligible = [c for c in controls if not c.is_auxiliary and c.card_type != "Weather"]
    if not eligible:
        return None
    named = [c for c in eligible if c.is_main_feature]
    pool = named or eligible
    return max(pool, key=lambda c: c.priority)


def self_setup(home, created_rooms=(), proposal_answer=None):
    controls = home.controls
    rooms = {r.id: r for r in home.rooms}
    lang = home.language

    # Room terms: own name, aliases, the lexicon class of the name.
    def terms_for(name, aliases=(), extra=()):
        words, pairs = tokens(name)
        terms = {"".join(words)} | set(words if len(words) == 1 else [])
        for a in aliases:
            terms.add("".join(tokens(a)[0]))
        cls = class_of(name)
        if cls:
            terms |= set(ROOM_LEXICON[cls][2])
        terms |= set(extra)
        return {t for t in terms if t}

    room_terms = [(r.id, terms_for(r.name, r.aliases)) for r in home.rooms]
    room_terms += [(cr["id"], terms_for(cr["name"], (), cr.get("terms", ()))) for cr in created_rooms]
    room_names = {r.id: r.name for r in home.rooms}
    room_names.update({cr["id"]: cr["name"] for cr in created_rooms})

    # 3a. Group merging (Includes).
    absorbed = {}
    group_cards = []
    for c in controls.values():
        if not c.includes or c.is_auxiliary or c.card_type != "Light" and c.card_type != "Switch" \
                and c.card_type != "Cover":
            continue
        members = [controls[m] for m in c.includes if m in controls]
        if not members:
            continue
        visible_members = [m for m in members if not m.is_auxiliary]
        group_cards.append((c, members, visible_members))

    def effective_room(ctrl):
        if ctrl.room:
            return ctrl.room
        if ctrl.device:
            return home.devices[ctrl.device].room
        return None

    for g, members, visible in group_cards:
        member_rooms = {effective_room(m) for m in members}
        if not visible:
            for m in members:
                absorbed[m.id] = g.id
            continue
        g_room = effective_room(g)
        if all(effective_room(m) is None for m in visible):
            for m in visible:
                absorbed[m.id] = g.id      # members have no place of their own: the group stands for them
            continue
        if len(member_rooms) == 1 and (g_room is None or g_room in member_rooms):
            for m in visible:
                absorbed[m.id] = g.id
            continue
        absorbed[g.id] = None             # cross-room group: rooms already show its members

    # 3b. Device cards and device-less cards.
    by_device = defaultdict(list)
    loose = []
    for c in controls.values():
        if c.id in absorbed:
            continue
        if c.device:
            by_device[c.device].append(c)
        else:
            loose.append(c)

    cards = []
    for device_id, ctrls in by_device.items():
        device = home.devices[device_id]
        device_room = device.room
        own_area = [c for c in ctrls if c.room and c.room != device_room and not c.is_auxiliary]
        rest = [c for c in ctrls if c not in own_area]
        for c in own_area:      # an entity placed in another area than its device gets its own card there
            cards.append(Card(f"control:{c.id}", c.id, [c.id], c.card_type, c.kind,
                              c.name or device.name, room=c.room, placed_by="area",
                              unavailable=c.unavailable))
        main = pick_main(rest)
        if main is None:
            continue
        others = [c.id for c in rest if not c.is_auxiliary and c is not main and c.card_type != "Weather"]
        name = main.name if main.is_user_named else device.name
        card = Card(f"device:{device_id}", main.id, [main.id] + others, main.card_type, main.kind, name,
                    room=main.room or device_room, placed_by="area" if (main.room or device_room) else "",
                    unavailable=main.unavailable)
        card.device = device
        cards.append(card)
    for c in loose:
        if c.is_auxiliary or c.card_type == "Weather":
            continue
        if not c.room and c.card_type != "Scene" and not c.includes:
            continue          # frontend rule: area-less entities without a device are not generated
        cards.append(Card(f"control:{c.id}", c.id, [c.id] + [m for m in c.includes if absorbed.get(m) == c.id],
                          c.card_type, c.kind, c.name or c.id, room=c.room,
                          placed_by="area" if c.room else "", unavailable=c.unavailable))

    # 3c. Placement of area-less cards: area temperature sources, scene members, then names.
    reading_room = {}
    for r in home.rooms:
        for src in (r.temperature, r.humidity):
            if src:
                reading_room[src] = r.id
    control_card = {}
    for card in cards:
        for cid in card.controls:
            control_card[cid] = card
    for card in cards:
        if card.room:
            continue
        if card.main in reading_room:
            card.room, card.placed_by = reading_room[card.main], "area reading"
            continue
        names = [card.name]
        dev = getattr(card, "device", None)
        if dev and dev.name not in names:
            names.append(dev.name)
        for n in names:
            m = match_room(n, room_terms)
            if m:
                card.room, card.placed_by = m[0], f"name {m[1]:.2f}"
                break
    for card in cards:   # scenes without area: the room holding most of their members
        if card.room or card.card_type != "Scene":
            continue
        member_rooms = defaultdict(int)
        state_members = scene_members.get(card.main, ())
        for m in state_members:
            owner = control_card.get(m)
            if owner and owner.room:
                member_rooms[owner.room] += 1
        if member_rooms:
            room, count = max(member_rooms.items(), key=lambda kv: kv[1])
            if count == len(state_members) and len(member_rooms) == 1:
                card.room, card.placed_by = room, "scene members"

    # 3d. Hidden by default (shown in edit mode, Show undoes).
    for card in cards:
        ctrl = controls[card.main]
        dev = getattr(card, "device", None)
        machine = is_machine_name(card.name) and not (dev and dev.is_user_named)
        if is_junk(card.name):
            card.hidden_reason = "junk name"
        elif card.card_type == "Sensor" and card.kind in TECHNICAL_SENSOR_KINDS:
            card.hidden_reason = "technical reading"
        elif card.card_type == "Detector" and card.kind not in DETECTOR_KINDS:
            card.hidden_reason = "technical reading"
        if machine and not card.hidden_reason:
            model = dev.model if dev else None
            card.name = model if model and len(model) <= 20 else generic_name(card, lang)

    # 3e. Rooms: room readings, controllable test, proposal.
    reading_sources = set(reading_room)
    for card in cards:
        if card.hidden_reason or card.card_type != "Sensor" or card.kind not in ROOM_READING_KINDS:
            continue
        r = rooms.get(card.room)
        area_source = r.temperature if r else None
        if card.main in reading_sources or (card.room and not area_source and card.kind == "temperature"):
            card.hidden_reason = "room temperature"   # it is what the room card and header show

    visible = [c for c in cards if not c.hidden_reason]
    by_area = [c for c in visible if c.placed_by in ("area", "area reading", "scene members")]
    coverage = len(by_area) / max(1, len(visible))
    proposal = None
    if proposal_answer is None and coverage < PROPOSAL_COVERAGE:
        proposal = propose_rooms(cards, home, lang)

    for card in cards:
        if not card.room:
            card.room, card.placed_by = MORE, card.placed_by or "more"
            if not card.hidden_reason and card.card_type in ("Sensor", "Detector"):
                card.hidden_reason = "reading without a room"
        if card.card_type in ("Camera", "Media"):
            card.size = "Wide"

    return arrange(home, cards, room_names, created_rooms), proposal, coverage


scene_members = {}


def generic_name(card, lang):
    nouns = {"Light": ("Licht", "Light"), "Switch": ("Schalter", "Switch"), "Sensor": ("Sensor", "Sensor"),
             "Detector": ("Melder", "Detector"), "Climate": ("Heizung", "Heating"), "Generic": ("Gerät", "Device")}
    de, en = nouns.get(card.card_type, ("Gerät", "Device"))
    return de if lang == "de" else en


def propose_rooms(cards, home, lang):
    clusters = defaultdict(list)
    area_classes = {class_of(r.name): r.id for r in home.rooms}
    for card in cards:
        if card.room or card.hidden_reason:
            continue
        names = [card.name] + ([card.device.name] if getattr(card, "device", None) else [])
        cls = next((class_of(n) for n in names if class_of(n)), None)
        if cls is None:
            for n in names:
                words, _ = tokens(n)
                for cl, (_, _, terms) in ROOM_LEXICON.items():
                    if any(term_score(w, t) >= 0.8 for w in words for t in terms):
                        cls = cl
                        break
                if cls:
                    break
        if cls:
            clusters[cls].append(card)
    proposal = []
    for cls, members in clusters.items():
        controllable = [c for c in members if c.card_type in CONTROLLABLE]
        if cls in area_classes:
            proposal.append({"room": area_classes[cls], "name": None, "class": cls, "cards": members})
        elif len(members) >= 2 and controllable:
            de, en, terms = ROOM_LEXICON[cls]
            proposal.append({"room": f"proposed:{cls}", "name": de if lang == "de" else en, "class": cls,
                             "cards": members})
    return proposal


def natural_key(text):
    return [int(p) if p.isdigit() else p for p in re.split(r"(\d+)", fold(text))]


def arrange(home, cards, room_names, created_rooms):
    levels = {lv.id: lv for lv in home.levels}
    level_index = {lv.id: i for i, lv in enumerate(home.levels)}

    by_creation = sorted(home.levels, key=lambda lv: lv.created_at)
    deliberate = [lv.id for lv in home.levels] != [lv.id for lv in by_creation] and \
        len({lv.created_at for lv in home.levels}) == len(home.levels)

    def level_rank(level_id):
        if level_id is None or level_id not in levels:
            return (2, 0, 0)
        if deliberate:
            return (0, level_index[level_id], 0)
        n = levels[level_id].number
        if n is None:
            return (1, level_index[level_id], 0)
        return (0, n if n >= 0 else 1000 - n, level_index[level_id])

    room_level = {r.id: r.level for r in home.rooms}
    room_order = {r.id: i for i, r in enumerate(home.rooms)}
    by_room = defaultdict(list)
    for card in cards:
        by_room[card.room].append(card)
    layout = []
    room_ids = [r.id for r in home.rooms] + [cr["id"] for cr in created_rooms] + [MORE]
    for room_id in room_ids:
        rc = by_room.get(room_id, [])
        visible = [c for c in rc if not c.hidden_reason]
        controllable = [c for c in visible if c.card_type in CONTROLLABLE]
        name = room_names.get(room_id, "Weitere" if home.language == "de" else "More")
        room_terms = set()
        if room_id in room_names:
            words, pairs = tokens(room_names[room_id])
            room_terms = {"".join(words)} | set(words)
            cls = class_of(room_names[room_id])
            if cls:
                room_terms |= set(ROOM_LEXICON[cls][2])
        room_terms_by_id[room_id] = room_terms
        for c in rc:
            c.full_name = c.name
            trimmed = display_name(c.name, room_terms)
            if trimmed and trimmed != c.name and trimmed[0].islower():
                trimmed = trimmed[0].upper() + trimmed[1:]
            if not trimmed:
                dev = getattr(c, "device", None)
                trimmed = f"{dev.manufacturer} {dev.model}" if dev and dev.model else generic_name(c, home.language)
            c.name = trimmed
        families = defaultdict(list)
        for c in rc:
            families[FAMILY[c.card_type]].append(c)
        if len(visible) < GROUPING_MIN_CARDS:
            groups = [("all", rc)]
        else:
            groups = [(f, families[f]) for f in FAMILY_ORDER if families.get(f)]
        for gname, gcards in groups:
            gcards.sort(key=lambda c: (c.hidden_reason is not None,
                                       FAMILY_ORDER.index(FAMILY[c.card_type]),
                                       0 if c.key.startswith("control:light.") else 1, natural_key(c.name)))
            for c in gcards:
                c.group = f"{room_id}/{gname}"
        lights = [c.main for c in visible if c.card_type == "Light"] if room_id != MORE else []
        layout.append({
            "id": room_id, "name": name, "level": room_level.get(room_id),
            "hidden": None if controllable else "no controllable card",
            "groups": groups, "lights": lights,
            "rank": (level_rank(room_level.get(room_id)) if room_id in room_level else (3, 0, 0),
                     room_order.get(room_id, 999)),
        })
    layout.sort(key=lambda r: (r["id"] == MORE, r["rank"]))
    return layout


room_terms_by_id = {}


# ---------------------------------------------------------------------------
# 4. Favourites before any use
# ---------------------------------------------------------------------------

TYPE_PLAUSIBILITY = {"Scene": 0.75, "Light": 0.8, "Lock": 0.7, "Cover": 0.6, "Media": 0.6, "Climate": 0.55,
                     "Switch": 0.5, "Camera": 0.45, "Generic": 0.3, "Sensor": 0.15, "Detector": 0.1}
FAVOURITE_SLOTS = 8          # frontend common-controls DEFAULT_LIMIT; a camera takes two slots


def plausible_favourites(layout, home):
    scored = []
    shown_rooms = [r for r in layout if not r["hidden"]]
    for index, room in enumerate(shown_rooms):
        room_weight = (0.5 if room["id"] == MORE else 1.0) / (1 + 0.15 * index)
        for _, gcards in room["groups"]:
            for c in gcards:
                if c.hidden_reason or c.unavailable:
                    continue
                w = TYPE_PLAUSIBILITY.get(c.card_type, 0.1)
                if c.card_type == "Scene" and room["id"] == MORE:
                    w, room_w = 1.0, 1.0           # home-wide scenes and scripts
                else:
                    room_w = room_weight
                if c.card_type == "Light" and len(c.controls) > 1:
                    w += 0.1                       # a light group stands for several lights
                scored.append((w * room_w, c, room["id"]))
    scored.sort(key=lambda s: -s[0])
    picked, per_room, per_type, slots = [], defaultdict(int), defaultdict(int), 0
    for score, c, room_id in scored:
        size = 2 if c.card_type == "Camera" else 1
        if per_room[room_id] >= 2 or per_type[c.card_type] >= 3 or slots + size > FAVOURITE_SLOTS:
            continue
        picked.append((round(score, 2), c.name, c.card_type, room_id))
        per_room[room_id] += 1
        per_type[c.card_type] += 1
        slots += size
    return picked


# ---------------------------------------------------------------------------
# 5. Changes: stored deviations, applied to whatever is generated now
# ---------------------------------------------------------------------------

def apply_changes(layout, changes):
    """layout: output of arrange(). changes: list of dicts, oldest first. Returns a flat view."""
    cards = {}
    placement = {}
    order = {}
    for room in layout:
        for gname, gcards in room["groups"]:
            gid = f"{room['id']}/{gname}"
            order[gid] = [c.key for c in gcards]
            for c in gcards:
                cards[c.key] = c
                placement[c.key] = gid
    generated_order = {g: list(keys) for g, keys in order.items()}
    generated_room = {k: g.split("/")[0] for k, g in placement.items()}
    names, hidden, shown, sizes = {}, set(), set(), {}
    user_order = {}
    for ch in changes:
        kind = ch["type"]
        if kind == "move" and ch["subject"] in cards:
            placement[ch["subject"]] = ch["into"]
            user_order[ch["into"]] = ch["order"]
        elif kind == "rename":
            names[ch["subject"]] = ch["name"]
        elif kind == "hide":
            hidden.add(ch["subject"]); shown.discard(ch["subject"])
        elif kind == "show":
            shown.add(ch["subject"]); hidden.discard(ch["subject"])
        elif kind == "resize":
            sizes[ch["subject"]] = ch["size"]
    containers = defaultdict(list)
    for key, gid in placement.items():
        containers[gid].append(key)
    result = {}
    for gid in set(order) | set(containers):
        members = set(containers.get(gid, []))
        if gid in user_order:
            seq = [k for k in user_order[gid] if k in members]
            gen = generated_order.get(gid, [])
            for k in gen:                       # newcomers go right after their generated predecessor
                if k in members and k not in seq:
                    i = gen.index(k)
                    anchor = next((p for p in reversed(gen[:i]) if p in seq), None)
                    seq.insert(seq.index(anchor) + 1 if anchor else 0, k)
            seq += [k for k in members if k not in seq]
        else:
            seq = [k for k in generated_order.get(gid, []) if k in members] + \
                  [k for k in members if k not in generated_order.get(gid, [])]
        room_id = gid.split("/")[0]

        def name_of(k):
            if k in names:
                return names[k]
            if generated_room[k] != room_id:
                return display_name(cards[k].full_name, room_terms_by_id.get(room_id, set())) or cards[k].full_name
            return cards[k].name
        result[gid] = [(k, name_of(k), sizes.get(k, cards[k].size),
                        (k in hidden) or (cards[k].hidden_reason is not None and k not in shown)) for k in seq]
    return result


# ---------------------------------------------------------------------------
# 6. Output
# ---------------------------------------------------------------------------

def show(home, layout, proposal, coverage, favourites):
    print(f"language={home.language} controls={len(home.controls)} coverage by area={coverage:.2f}")
    for room in layout:
        visible = sum(1 for _, g in room["groups"] for c in g if not c.hidden_reason)
        hidden = sum(1 for _, g in room["groups"] for c in g if c.hidden_reason)
        flag = f"  [room hidden: {room['hidden']}]" if room["hidden"] else ""
        print(f"\n## {room['name']} ({room['id']}, level {room['level']}) cards={visible} hidden={hidden} "
              f"room light={len(room['lights'])}{flag}")
        for gname, gcards in room["groups"]:
            if gname != "all":
                print(f"   -- {gname}")
            for c in gcards:
                extra = f"  <hidden: {c.hidden_reason}>" if c.hidden_reason else ""
                un = " (unavailable)" if c.unavailable else ""
                inc = f" +{len(c.controls) - 1}" if len(c.controls) > 1 else ""
                print(f"   {c.card_type:8} {c.size:5} {c.name!r}{un}{inc}  [{c.placed_by}]{extra}")
    if proposal:
        print("\n## Room proposal")
        for p in proposal:
            label = p["name"] or f"existing {p['room']}"
            print(f"   {label}: " + ", ".join(c.name for c in p["cards"]))
    print("\n## Favourites before any use")
    for f in favourites:
        print("  ", f)


def main():
    fixture = sys.argv[1]
    answer = None
    if "--proposal" in sys.argv:
        answer = sys.argv[sys.argv.index("--proposal") + 1]
    t0 = time.perf_counter()
    home = map_home(fixture)
    with open(f"{fixture}/get_states.json", encoding="utf-8") as f:
        for s in json.load(f):
            if s["entity_id"].startswith("scene."):
                scene_members[s["entity_id"]] = tuple(s["attributes"].get("entity_id") or ())
    created = []
    layout, proposal, coverage = self_setup(home)
    if answer == "confirm" and proposal:
        created = [{"id": p["room"], "name": p["name"], "terms": ROOM_LEXICON[p["class"]][2]}
                   for p in proposal if p["name"]]
        home = map_home(fixture)
        layout, proposal, coverage = self_setup(home, created, "confirm")
    elif answer == "skip":
        layout, proposal, coverage = self_setup(home, (), "skip")
    t1 = time.perf_counter()
    favourites = plausible_favourites(layout, home)
    show(home, layout, proposal, coverage, favourites)
    print(f"\nself-setup took {1000 * (t1 - t0):.1f} ms in CPython (mapping included)")
    if "--scenarios" in sys.argv:
        if home.levels:
            scenarios(fixture)
        else:
            grown_scenarios(fixture)


def grown_scenarios(fixture):
    print("\n# New devices after the proposal was confirmed (grown)")
    home = map_home(fixture)
    _, proposal, _ = self_setup(home)
    created = [{"id": p["room"], "name": p["name"], "terms": ROOM_LEXICON[p["class"]][2]}
               for p in proposal if p["name"]]
    template = home.controls["light.x_spot_bad_1"]
    for dev_id, name, area in (("n1", "Deckenlampe Bad", None), ("n2", "Spiegelschrank Badezimmer", None),
                               ("n3", "Leselampe", "wohnzimmer"), ("n4", "Kinderzimmer Nachtlicht", None),
                               ("n5", "0x00124b0029aa31f0", None)):
        home.devices[dev_id] = Device(dev_id, name, False, area, None, "TRADFRI bulb E14 W op/ch 400lm", "IKEA",
                                      False)
        home.controls[f"light.{dev_id}"] = replace(template, id=f"light.{dev_id}", device=dev_id, room=None)
    layout, _, _ = self_setup(home, created, "confirm")
    for room in layout:
        for _, g in room["groups"]:
            for c in g:
                if c.main.startswith("light.n"):
                    print(f"   {c.full_name!r:32} -> {room['name']} as {c.name!r} [{c.placed_by}]")


def flat(result, gid):
    return [(n, "hidden" if h else "") for k, n, s, h in result.get(gid, [])]


def scenarios(fixture):
    print("\n# Change scenarios (tidy)")
    home = map_home(fixture)
    layout, _, _ = self_setup(home)
    kitchen = next(r for r in layout if r["id"] == "kitchen")
    gid = "kitchen/all"
    keys = [c.key for _, g in kitchen["groups"] for c in g]
    print("generated kitchen:", flat(apply_changes(layout, []), gid))
    coffee = next(c.key for _, g in kitchen["groups"] for c in g if c.name == "Coffee Machine")
    window = next(c.key for _, g in kitchen["groups"] for c in g if c.name == "Window")
    new_order = [coffee] + [k for k in keys if k != coffee]
    changes = [
        {"type": "move", "subject": coffee, "into": gid, "order": new_order},
        {"type": "rename", "subject": coffee, "name": "Kaffee"},
        {"type": "hide", "subject": window},
    ]
    print("after move/rename/hide:", flat(apply_changes(layout, changes), gid))
    # A new light appears in the kitchen in Home Assistant.
    home.controls["light.kitchen_pendant"] = replace(home.controls["light.kitchen_ceiling"],
                                                     id="light.kitchen_pendant", device="new-device")
    home.devices["new-device"] = Device("new-device", "Kitchen Pendant", False, "kitchen", None, "x", "y", False)
    layout2, _, _ = self_setup(home)
    print("new device in kitchen:", flat(apply_changes(layout2, changes), gid))
    # The coffee machine is removed in Home Assistant.
    coffee_device = coffee.split(":", 1)[1]
    for cid in [c for c, v in home.controls.items() if v.device == coffee_device]:
        del home.controls[cid]
    layout3, _, _ = self_setup(home)
    print("coffee machine removed:", flat(apply_changes(layout3, changes), gid))
    # Move a card to another room, then reset the source room.
    living = "living_room/light"
    ceiling = next(c.key for r in layout3 if r["id"] == "kitchen" for _, g in r["groups"] for c in g
                   if c.name == "Ceiling")
    move = {"type": "move", "subject": ceiling, "into": living,
            "order": [ceiling] + [c.key for r in layout3 if r["id"] == "living_room" for n, g in r["groups"]
                                  if n == "light" for c in g]}
    res = apply_changes(layout3, changes + [move])
    print("ceiling moved to living room lights:", [n for n, _ in flat(res, living)])
    print("kitchen after move:", [n for n, _ in flat(res, gid)])
    kept = [c for c in changes + [move] if not touches_room(c, "kitchen", layout3)]
    print("kitchen after reset of kitchen:", [n for n, _ in flat(apply_changes(layout3, kept), gid)],
          "| living lights:", [n for n, _ in flat(apply_changes(layout3, kept), living)])


def touches_room(change, room_id, layout):
    generated_room = {c.key: r["id"] for r in layout for _, g in r["groups"] for c in g}
    subject_room = generated_room.get(change.get("subject"))
    into_room = change.get("into", "").split("/")[0] if change.get("into") else None
    return room_id in (subject_room, into_room)


if __name__ == "__main__":
    main()
