"""Layout option 2 prototype: one plausibility table, one threshold, a keyed change list.

Run: python3 -I selfsetup.py <fixture dir> [--no-areas] [--changes]
The first block stands in for :ha-client's mapping; everything after it stands in for :layout.
"""
import json
import re
import sys
import unicodedata
from dataclasses import dataclass, field, replace

# ---------------------------------------------------------------- mapping (:ha-client stand-in)

CARD_TYPE = {
    "light": "Light", "switch": "Switch", "input_boolean": "Switch", "climate": "Climate",
    "water_heater": "Climate", "cover": "Cover", "media_player": "Media", "scene": "Scene",
    "script": "Scene", "sensor": "Sensor", "binary_sensor": "Detector", "lock": "Lock",
    "camera": "Camera",
}
GENERIC_KIND = {"fan", "vacuum", "valve", "humidifier", "lawn_mower"}
NOT_A_CONTROL = {"weather"}


@dataclass(frozen=True)
class Control:
    id: str
    device: str | None
    area: str | None          # the entity's own area
    type: str
    kind: str
    own_name: str | None      # registry display "en": None means "the main feature of its device"
    title: str                # friendly name, for controls without a device
    includes: tuple = ()
    auxiliary: bool = False
    order: int = 0


@dataclass(frozen=True)
class Device:
    id: str
    name: str
    area: str | None          # effective area: own, else the parent's (child devices)
    words: frozenset          # manufacturer and model tokens


@dataclass(frozen=True)
class Area:
    id: str
    name: str
    aliases: tuple
    level: tuple              # (no level, below ground, distance from ground): ground first, then up, then down
    order: int


def load(path, drop_areas=False):
    j = lambda name: json.load(open(f"{path}/{name}.json", encoding="utf-8"))
    states = {s["entity_id"]: s for s in j("get_states")}
    levels = {f["floor_id"]: f["level"] for f in j("floor_registry_list")}
    rank = lambda f: (2, 0, 0) if f not in levels else (1, 0, 0) if levels[f] is None else (0, levels[f] < 0, abs(levels[f]))
    areas = [] if drop_areas else [
        Area(a["area_id"], a["name"], tuple(a["aliases"]), rank(a["floor_id"]), i)
        for i, a in enumerate(j("area_registry_list"))]
    raw_devices = {d["id"]: d for d in j("device_registry_list")}
    devices = {}
    for d in raw_devices.values():
        if d.get("disabled_by"):
            continue
        parent = raw_devices.get(d.get("parent_device_id") or "")
        area = d.get("area_id") or (parent or {}).get("area_id")
        source = parent or d
        words = frozenset(tokens(" ".join(filter(None, [source.get("manufacturer"), source.get("model")]))))
        devices[d["id"]] = Device(d["id"], d.get("name_by_user") or d["name"], None if drop_areas else area, words)
    controls = []
    for i, e in enumerate(j("entity_registry_list_for_display")["entities"]):
        domain = e["ei"].split(".")[0]
        state = states.get(e["ei"])
        if domain in NOT_A_CONTROL or state is None or (e.get("di") and e["di"] not in devices):
            continue
        attrs = state["attributes"]
        card_type = CARD_TYPE.get(domain, "Generic")
        kind = domain if domain in GENERIC_KIND else attrs.get("device_class") or ("script" if domain == "script" else "none")
        includes = tuple(attrs.get("entity_id", ())) if e["pl"] == "group" or domain == "scene" else ()
        controls.append(Control(
            e["ei"], e.get("di"), None if drop_areas else e.get("ai"), card_type, kind, e.get("en"),
            attrs.get("friendly_name", e["ei"]), includes, "ec" in e or bool(e.get("hb")), i))
    return areas, devices, controls

# ---------------------------------------------------------------- self-setup (:layout)

BASE = {  # plausibility of a control as the card of its device, 0..8
    ("Light", "*"): 8, ("Climate", "*"): 8, ("Cover", "garage"): 6, ("Cover", "gate"): 6,
    ("Cover", "door"): 6, ("Cover", "*"): 7, ("Lock", "*"): 7, ("Media", "*"): 7,
    ("Scene", "script"): 5, ("Scene", "*"): 6, ("Switch", "outlet"): 6, ("Switch", "*"): 5,
    ("Generic", "fan"): 6, ("Generic", "vacuum"): 6, ("Generic", "lawn_mower"): 6,
    ("Generic", "valve"): 5, ("Generic", "humidifier"): 5, ("Generic", "*"): 0, ("Camera", "*"): 5,
    **{("Detector", k): 5 for k in ("door", "window", "garage_door", "opening", "smoke", "moisture", "gas", "carbon_monoxide")},
    **{("Detector", k): 4 for k in ("motion", "occupancy", "presence")}, ("Detector", "*"): 1,
    ("Sensor", "temperature"): 4,
    **{("Sensor", k): 3 for k in ("humidity", "carbon_dioxide", "pm25", "pm10", "aqi")},
    **{("Sensor", k): 2 for k in ("power", "energy", "illuminance")}, ("Sensor", "*"): 1,
}
CARD_THRESHOLD = 4
UNCURATED_PENALTY = 5
OWN_AREA_BONUS = 2
NOT_CONTROLLABLE = {"Sensor", "Detector", "Camera"}
MARKER_WORDS = re.compile(r"\b(test|unused|deprecated|do not use)\b", re.I)
FAMILIES = [("lights", {"Light"}), ("climate", {"Climate", "Sensor"}), ("covers", {"Cover"}), ("media", {"Media"}),
            ("security", {"Lock", "Camera", "Detector"}), ("scenes", {"Scene"}), ("others", {"Switch", "Generic", "Sensor"})]
CLIMATE_SENSORS = {"temperature", "humidity", "carbon_dioxide", "pm25", "pm10", "aqi"}
STOP_WORDS = {w.lower() for w, _ in BASE} | {k for _, k in BASE}
MORE = "more"
FAVOURITE_LIMIT = 8
MIN_USE = 2.0


def tokens(text):
    text = unicodedata.normalize("NFKD", text.replace("ß", "ss"))
    return re.findall(r"[a-z0-9]+", "".join(c for c in text if not unicodedata.combining(c)).lower())


def uncurated(name):
    serial = any(len(t) >= 6 and re.fullmatch(r"(0x)?[0-9a-f]+", t) and sum(c.isdigit() for c in t) >= 2 for t in tokens(name))
    marked = re.match(r"([^\w]|[^\W\d_]{1,2}_)", name) is not None or MARKER_WORDS.search(name) is not None
    return serial or marked


def base(c):
    return BASE.get((c.type, c.kind), BASE[(c.type, "*")])


def whole_words(name_tokens, word_tokens):
    n = len(word_tokens)
    return any(name_tokens[i:i + n] == word_tokens for i in range(len(name_tokens) - n + 1))


def matches(name_tokens, word_tokens):
    """The room or cluster word occurs in the name, as words or as the start of a compound."""
    if whole_words(name_tokens, word_tokens):
        return True
    return len(word_tokens) == 1 and len(word_tokens[0]) >= 4 and any(t.startswith(word_tokens[0]) for t in name_tokens)


def trim(name, word_tokens):
    """Drop a leading or trailing room word, keeping the original spelling of the rest."""
    words, n = name.split(), len(word_tokens)
    if len(words) > n and tokens(" ".join(words[:n])) == word_tokens:
        return " ".join(words[n:])
    if len(words) > n and tokens(" ".join(words[-n:])) == word_tokens:
        return " ".join(words[:-n])
    return name


@dataclass(frozen=True)
class Card:
    id: str                   # the main control's id
    type: str
    kind: str
    name: str
    score: int
    room: str | None
    placed_by: str            # area, group, name, more
    includes: tuple = ()
    size: str = "small"
    hidden: bool = False


@dataclass(frozen=True)
class Room:
    id: str
    name: str
    level: tuple
    order: int
    word: tuple = ()
    hidden: bool = False


@dataclass
class Group:
    id: str
    title: str
    cards: list
    word: tuple = ()


@dataclass
class Layout:
    rooms: list                                   # Room, in order
    groups: dict = field(default_factory=dict)    # room id -> [Group]
    favourites: list = field(default_factory=list)
    pinned: list = field(default_factory=list)


def card_name(c, d):
    if d is None or c.area:
        return c.own_name or c.title
    names_more_than_kind = c.own_name and tokens(c.own_name) != tokens(c.kind.replace("_", " "))
    return c.own_name if uncurated(d.name) and names_more_than_kind else d.name


def candidate_cards(devices, controls):
    slices = {}
    for c in controls:
        if not c.auxiliary:
            slices.setdefault((c.device, c.area) if c.device else (c.id, None), []).append(c)
    cards = []
    for members in slices.values():
        main = max(members, key=lambda c: (base(c), c.own_name is None, -c.order))
        d = devices.get(main.device)
        name = card_name(main, d)
        score = base(main) - UNCURATED_PENALTY * uncurated(name) + OWN_AREA_BONUS * (main.area is not None)
        if score >= CARD_THRESHOLD:
            area = main.area or (d.area if d else None)
            cards.append(Card(main.id, main.type, main.kind, name, score, area, "area" if area else "", main.includes))
    return cards


def clusters(cards, devices_words):
    """Words that name places: shared by two or more cards of two or more card types, not a vendor or model word."""
    found = set()
    for card in cards:
        ts = [t for t in tokens(card.name) if len(t) >= 3 and not t.isdigit()]
        found |= {tuple(ts[i:i + n]) for n in (1, 2) for i in range(len(ts) - n + 1)}
    found = {w for w in found if not set(w) <= STOP_WORDS | devices_words}
    support = {w: {c.id: c for c in cards if whole_words(tokens(c.name), list(w))} for w in found}
    share = lambda s: max(sum(c.type == t for c in s.values()) for t in {c.type for c in s.values()}) / len(s)
    good = {w: s for w, s in support.items() if len(s) >= 2 and share(s) <= 2 / 3}
    longer = lambda w: [o for o in good if len(o) > len(w) and matches(list(o), list(w))]
    good = {w: s for w, s in good.items() if not all(any(cid in good[o] for o in longer(w)) for cid in s) or not longer(w)}
    return sorted(good, key=lambda w: (-len(good[w]), w))


def spelled(word, cards):
    for c in cards:
        for i, t in enumerate(c.name.split()):
            if tokens(t) == list(word[:1]):
                return " ".join(c.name.split()[i:i + len(word)])
    return " ".join(word).title()


def self_setup(areas, devices, controls, use, created=(), proposal_accepted=False):
    """created: (room id, name) of rooms made in edit mode; like areas, they take devices by name."""
    cards = candidate_cards(devices, controls)
    vendor = frozenset().union(*(d.words for d in devices.values())) if devices else frozenset()
    rooms = [Room(a.id, a.name, a.level, a.order, tuple(tokens(a.name))) for a in areas]
    words = {a.id: [tuple(tokens(x)) for x in (a.name, *a.aliases)] for a in areas}
    if not areas and proposal_accepted:
        rooms = [Room("proposed:" + "_".join(w), spelled(w, cards), (0, 0, 0), i, w) for i, w in enumerate(clusters(cards, vendor))]
        words = {r.id: [r.word] for r in rooms}
    for i, (room_id, name) in enumerate(created):
        rooms.append(Room(room_id, name, (3, 0, 0), i, tuple(tokens(name))))
        words[room_id] = [tuple(tokens(name))]
    explicit = {c.id: c.area or (devices[c.device].area if c.device else None) for c in controls}

    def by_name(card):
        hits = [(len(" ".join(w)), -r.order, r.id) for r in rooms for w in words[r.id] if w and matches(tokens(card.name), list(w))]
        return max(hits)[2] if hits else None

    def by_includes(card):
        found = {explicit.get(m) for m in card.includes} - {None}
        return found.pop() if len(found) == 1 else None

    placed = {}
    for c in cards:
        for how, room in (("area", c.room), ("name", by_name(c)), ("includes", by_includes(c)), ("more", MORE)):
            if room:
                placed[c.id] = replace(c, room=room, placed_by=how)
                break
    for g in [c for c in placed.values() if c.includes and c.room != MORE]:
        for m in g.includes:
            member = placed.get(m)
            if member and member.type == g.type and (member.placed_by != "area" or member.room == g.room):
                del placed[m]  # a duplicate: the group card stands for it
    cards = list(placed.values())

    room_use = {}
    for c in cards:
        room_use[c.room] = room_use.get(c.room, 0) + use.get(c.id, 0)
    rooms.sort(key=lambda r: (r.level, -room_use.get(r.id, 0), r.order))
    rooms.append(Room(MORE, "More", (9, 0, 0), 0))
    layout = Layout(rooms=[])
    for r in rooms:
        mine = [c for c in cards if c.room == r.id]
        groups = []
        if r.id == MORE:
            for w in clusters(mine, vendor):
                hit = [c for c in mine if matches(tokens(c.name), list(w))]
                if len(hit) >= 2:
                    groups.append(Group("cluster:" + "_".join(w), spelled(w, hit), hit, w))
                    mine = [c for c in mine if c not in hit]
        for family, types in FAMILIES:
            fam = [c for c in mine if c.type in types and (c.type != "Sensor" or (c.kind in CLIMATE_SENSORS) == (family == "climate"))]
            if fam:
                groups.append(Group("family:" + family, family, fam))
        for g in groups:
            g.cards.sort(key=lambda c: (-c.score, trim(c.name, list(r.word)).lower()))
        layout.groups[r.id] = groups
        controllable = any(c.type not in NOT_CONTROLLABLE for g in groups for c in g.cards)
        layout.rooms.append(replace(r, hidden=not controllable))
    return layout


def visible_cards(layout):
    return [c for r in layout.rooms if not r.hidden for g in layout.groups[r.id] for c in g.cards if not c.hidden]


def fill_favourites(layout, use):
    operable = [c for c in visible_cards(layout) if c.type not in NOT_CONTROLLABLE]
    used = sorted((c for c in operable if use.get(c.id, 0) >= MIN_USE), key=lambda c: -use[c.id])
    by_type = {}
    for c in sorted(operable, key=lambda c: -c.score):
        by_type.setdefault(c.type, []).append(c)
    rounds = [sorted((v[i] for v in by_type.values() if i < len(v)), key=lambda c: -c.score) for i in range(len(operable))]
    pinned = [c for p in layout.pinned for c in operable if c.id == p]
    seen, out = set(), []
    for c in [*pinned, *used, *(c for r in rounds for c in r)]:
        if c.id not in seen and len(out) < FAVOURITE_LIMIT:
            seen.add(c.id)
            out.append(c)
    layout.favourites = out
    return layout

# ---------------------------------------------------------------- changes (:layout)


def key(ch):
    t = ch["type"]
    if t in ("hide", "show"):
        return ("visibility", ch["card"])
    if t in ("pin", "unpin"):
        return ("pin", ch["card"])
    if t == "move":
        return ("move", ch["room"], ch["group"])
    return (t, ch.get("card") or ch.get("room"))


def record(changes, ch):
    """The latest change per key wins; a move also releases its cards from older moves."""
    out = [c for c in changes if key(c) != key(ch)]
    if ch["type"] == "move":
        out = [{**c, "cards": [x for x in c["cards"] if x not in ch["cards"]]} if c["type"] == "move" else c for c in out]
    return out + [ch]


def merge_order(stored, current):
    """Stored order first; every other current card goes right after its nearest current predecessor."""
    result = list(stored)
    for i, k in enumerate(current):
        if k not in result:
            before = next((p for p in reversed(current[:i]) if p in result), None)
            result.insert(result.index(before) + 1 if before else 0, k)
    return result


def find(layout, card_id):
    for r in layout.rooms:
        for g in layout.groups[r.id]:
            for i, c in enumerate(g.cards):
                if c.id == card_id:
                    return g, i
    return None


def created_rooms(changes):
    return [(c["room"], c["name"]) for c in changes if c["type"] == "create_room"]


def apply(layout, changes):
    for ch in changes:
        t = ch["type"]
        if t == "move":
            groups = layout.groups.get(ch["room"])
            target = next((g for g in groups or [] if g.id == ch["group"]), None)
            if target is None and groups is not None and ch["group"].startswith("family:"):
                target = Group(ch["group"], ch["group"][len("family:"):], [])
                families = [f for f, _ in FAMILIES]
                rank = lambda g: (g.id.startswith("family:"), families.index(g.title) if g.id.startswith("family:") else 0)
                groups[:] = sorted([*groups, target], key=rank)
            if target is None:
                continue  # the room or group is gone: its cards stay where self-setup puts them
            current = [c.id for c in target.cards]
            moved = {}
            for card_id in ch["cards"]:
                if at := find(layout, card_id):
                    moved[card_id] = at[0].cards.pop(at[1])
            pool = {c.id: c for c in target.cards} | moved
            target.cards[:] = [pool[k] for k in merge_order([k for k in ch["cards"] if k in moved], current) if k in pool]
        elif t in ("hide", "show", "rename", "resize"):
            if (at := find(layout, ch["card"])) is None:
                continue  # removed in Home Assistant: the change vanishes with it
            g, i = at
            field_ = {"hide": ("hidden", True), "show": ("hidden", False), "rename": ("name", ch.get("name")), "resize": ("size", ch.get("size"))}[t]
            g.cards[i] = replace(g.cards[i], **{field_[0]: field_[1]})
        elif t == "pin":
            layout.pinned.append(ch["card"])
    return layout


def reset_room(changes, generated, current, room):
    """Drop every change that touches the room as generated or as it is now."""
    def room_of(lay, card_id):
        return next((r.id for r in lay.rooms for g in lay.groups[r.id] for c in g.cards if c.id == card_id), None)

    def touches(ch):
        if ch["type"] in ("pin", "unpin", "create_room"):
            return False  # pins belong to Home; a created room stays and becomes automatic
        cards = ch.get("cards") or [ch.get("card")]
        return room in {ch.get("room")} | {room_of(lay, c) for lay in (generated, current) for c in cards}
    return [c for c in changes if not touches(c)]

# ---------------------------------------------------------------- output


def show(layout, title):
    print(f"=== {title}")
    print("favourites:", ", ".join(f"{c.name} [{c.type}]" for c in layout.favourites) or "-")
    for r in layout.rooms:
        n = sum(len(g.cards) for g in layout.groups[r.id])
        if not n:
            continue
        print(f"\n# {r.name}{'  (stays out: nothing controllable)' if r.hidden else ''}  [{n} cards]")
        for g in layout.groups[r.id]:
            shown = []
            for c in g.cards:
                name = trim(trim(c.name, list(r.word)), list(g.word)) if r.word or g.word else c.name
                tags = c.type[:3] + f" {c.score}" + ("" if c.placed_by == "area" else " " + c.placed_by)
                shown.append(f"{name}{' (hidden)' if c.hidden else ''}{' (' + c.size + ')' if c.size != 'small' else ''} <{tags}>")
            print(f"  {g.title}: " + ", ".join(shown))
    print()


def run(areas, devices, controls, use, changes=(), proposal_accepted=False):
    generated = self_setup(areas, devices, controls, use, created_rooms(changes), proposal_accepted)
    layout = apply(generated, changes)
    layout.groups = {r: [g for g in gs if g.cards or not g.id.startswith("family:")] for r, gs in layout.groups.items()}
    layout.rooms = [replace(r, hidden=not r.id.startswith("created:") and not any(
        c.type not in NOT_CONTROLLABLE and not c.hidden for g in layout.groups[r.id] for c in g.cards)) for r in layout.rooms]
    return fill_favourites(layout, use)


def audit(areas, devices, controls):
    """Every slice that gets no card, and why."""
    shown = {c.id for r in self_setup(areas, devices, controls, {}).groups.values() for g in r for c in g.cards}
    slices = {}
    for c in controls:
        slices.setdefault((c.device, c.area) if c.device else (c.id, None), []).append(c)
    print("=== no card, and why")
    for members in slices.values():
        usable = [c for c in members if not c.auxiliary]
        if any(c.id in shown for c in usable):
            continue
        d = devices.get(members[0].device)
        label = d.name if d else members[0].title
        if not usable:
            print(f"  {label}: only auxiliary controls")
            continue
        main = max(usable, key=lambda c: (base(c), c.own_name is None, -c.order))
        name = card_name(main, d)
        score = base(main) - UNCURATED_PENALTY * uncurated(name) + OWN_AREA_BONUS * (main.area is not None)
        why = "merged into a group card" if score >= CARD_THRESHOLD else f"plausibility {score} < {CARD_THRESHOLD}" + (" (uncurated name)" if uncurated(name) else "")
        print(f"  {label}: {main.id} {main.type}/{main.kind}: {why}")


def main():
    path, flags = sys.argv[1], set(a for a in sys.argv[2:] if a.startswith("--"))
    areas, devices, controls = load(path, drop_areas="--no-areas" in flags)
    if "--no-areas" in flags:
        show(run(areas, devices, controls, {}), f"{path} without areas, proposal skipped")
        accepted = run(areas, devices, controls, {}, proposal_accepted=True)
        print("proposed rooms:", ", ".join(r.name for r in accepted.rooms if r.id != MORE))
        show(accepted, f"{path} without areas, proposal accepted")
        return
    show(run(areas, devices, controls, {}), f"{path}: generated, before any use")
    if "--audit" in flags:
        audit(areas, devices, controls)
    if "--create-rooms" in flags:
        changes, names = [], sys.argv[sys.argv.index("--create-rooms") + 1].split(",")
        for name in names:
            changes = record(changes, {"type": "create_room", "room": "created:" + name.lower(), "name": name})
        print("stored changes:", json.dumps(changes, ensure_ascii=False), "\n")
        show(run(areas, devices, controls, {}, changes), f"after creating the rooms {', '.join(names)} in edit mode")
    if "--changes" not in flags:
        return
    lights = [c.id for c in self_setup(areas, devices, controls, {}).groups["living_room"][0].cards]
    changes = []
    for ch in [{"type": "move", "room": "living_room", "group": "family:lights", "cards": lights[::-1]},
               {"type": "hide", "card": "light.floor_lamp"},
               {"type": "rename", "card": "light.tv_backlight", "name": "Glow"},
               {"type": "move", "room": "living_room", "group": "family:others", "cards": ["switch.coffee_machine"]},
               {"type": "resize", "card": "media_player.living_room_tv", "size": "wide"},
               {"type": "pin", "card": "lock.front_door_lock"}]:
        changes = record(changes, ch)
    print("stored changes:", json.dumps(changes, ensure_ascii=False), "\n")
    use = {"light.kitchen_ceiling": 6.0, "scene.relax": 3.0, "light.bedside_lamp_left": 1.0}
    show(run(areas, devices, controls, use, changes), "with changes and some use")
    # Underneath, Home Assistant adds a lamp next to the TV backlight, removes the floor lamp and the Office area.
    new = Control("light.reading_lamp", "dev_new", None, "Light", "none", None, "Reading Lamp", order=-1)
    devices2 = {k: (replace(d, area=None) if d.area == "office" else d) for k, d in devices.items()}
    devices2["dev_new"] = Device("dev_new", "Living Room Reading Lamp", "living_room", frozenset())
    controls2 = [c for c in controls if c.id != "light.floor_lamp"] + [new]
    areas2 = [a for a in areas if a.id != "office"]
    after = run(areas2, devices2, controls2, use, changes)
    show(after, "after Home Assistant added Reading Lamp, removed Floor Lamp and the Office area")
    generated = self_setup(areas2, devices2, controls2, use, created_rooms(changes))
    changes = reset_room(changes, generated, after, "living_room")
    print("stored changes after reset of Living Room:", json.dumps(changes, ensure_ascii=False), "\n")
    show(run(areas2, devices2, controls2, use, changes), "after reset of Living Room")


if __name__ == "__main__":
    main()
