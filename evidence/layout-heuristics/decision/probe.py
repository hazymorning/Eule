"""Probe the decision's proposal trigger and More grouping on the lab fixtures.
Run: python3 -I probe.py <fixture dir>"""
import json, os, shutil, sys, tempfile
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fav

captured = {}
orig_arrange = fav.arrange
def arrange(home, cards, room_names, created_rooms):
    captured["cards"] = list(cards)
    return orig_arrange(home, cards, room_names, created_rooms)
fav.arrange = arrange
fav.PROPOSAL_COVERAGE = 1.01   # always compute the proposal; the trigger is decided below

def load_states(fixture):
    fav.scene_members.clear()
    with open(f"{fixture}/get_states.json", encoding="utf-8") as f:
        for s in json.load(f):
            if s["entity_id"].startswith("scene."):
                fav.scene_members[s["entity_id"]] = tuple(s["attributes"].get("entity_id") or ())

def run(fixture, label):
    load_states(fixture)
    home = fav.map_home(fixture)
    layout, proposal, coverage = fav.self_setup(home)
    cards = captured["cards"]
    visible = [c for c in cards if not c.hidden_reason]
    by_registry_area = [c for c in visible if c.placed_by == "area" and c.card_type in fav.CONTROLLABLE]
    trigger = len(by_registry_area) == 0
    print(f"== {label}: areas={len(home.rooms)} visible cards={len(visible)} "
          f"coverage(option 3)={coverage:.2f} controllable cards placed by registry area={len(by_registry_area)} "
          f"-> proposal {'SHOWN' if trigger else 'not shown'} (decision trigger); "
          f"{'shown' if coverage < 0.5 else 'not shown'} under the 50 % trigger")
    if trigger:
        for p in proposal or []:
            print(f"   proposed: {p['name'] or '(area ' + p['room'] + ')'}: {len(p['cards'])} cards: "
                  + ", ".join(c.name for c in p['cards']))
    # More grouped by room word (decision, Weitere groups)
    load_states(fixture)
    home = fav.map_home(fixture)
    fav.self_setup(home, (), "skip")
    cards = captured["cards"]
    more = [c for c in cards if c.room == fav.MORE and not c.hidden_reason]
    groups = {}
    for c in more:
        dev = home.devices.get(c.key) if c.key in home.devices else None
        names = [c.name] + ([dev.name] if dev else [])
        cls = next((fav.class_of(n) for n in names if fav.class_of(n)), None)
        groups.setdefault(cls, []).append(c)
    print(f"   More without a proposal: {len(more)} shown cards")
    for cls, members in sorted(groups.items(), key=lambda kv: (kv[0] is None, kv[0] or "")):
        if cls is None:
            continue
        ctrl = [m for m in members if m.card_type in fav.CONTROLLABLE]
        tag = "room-word group" if len(members) >= 2 and ctrl else "stays in type groups (fewer than 2)"
        print(f"   {fav.ROOM_LEXICON[cls][0]:14} {len(members)}: " + ", ".join(m.name for m in members) + f"  [{tag}]")
    print(f"   no room word: {len(groups.get(None, []))} cards in type groups")

def variant(fixture, mode):
    d = tempfile.mkdtemp(prefix=f"probe-{mode}-")
    for f in os.listdir(fixture):
        if f.endswith(".json"):
            shutil.copy(f"{fixture}/{f}", d)
    def rewrite(name, fn):
        p = f"{d}/{name}.json"
        with open(p, encoding="utf-8") as fh:
            data = json.load(fh)
        data = fn(data)
        with open(p, "w", encoding="utf-8") as fh:
            json.dump(data, fh)
    def strip_area(items):
        for i in items:
            if "area_id" in i:
                i["area_id"] = None
        return items
    rewrite("device_registry_list", strip_area)
    rewrite("entity_registry_list", strip_area)
    if mode == "no-areas":
        rewrite("area_registry_list", lambda a: [])
    return d

fixture = sys.argv[1]
run(fixture, "grown as recorded")
run(variant(fixture, "onboarding-empty"), "grown, every area emptied (onboarding areas kept, nothing assigned)")
run(variant(fixture, "no-areas"), "grown, no areas at all")
