"""Compare the favourite's compound rule (any room word of >= 5 letters as a prefix, >= 3 letters left)
with the decision's rule (only listed German stems as a prefix, >= 1 letter left) on both fixtures and
on the likely-German probe names of comparison section 4.3."""
import json, os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fav

STEMS = {"wohnzimmer", "stube", "kueche", "esszimmer", "schlafzimmer", "kinderzimmer", "badezimmer", "flur",
         "diele", "treppenhaus", "arbeitszimmer", "buero", "keller", "waschkueche", "hauswirtschaftsraum",
         "garage", "garten", "terrasse", "balkon", "gaestezimmer", "dachboden"}
orig = fav.term_score
def stem_score(token, term):
    if token == term:
        return 1.0
    if term in STEMS and token.startswith(term) and len(token) > len(term):
        return 0.9
    return 0.0

PROBES = ["Halloween Deko", "Hallenbad Pumpe", "Hausspeicher", "Batteriespeicher Ladung", "Stufe Beleuchtung",
          "Officejet Pro", "Kinderwagen Ladegerät", "Livng Room Lamp", "Badheizkörper", "Garagen-Tor",
          "Küchenlicht", "Kellerfenster", "Flurlicht", "Gartenpumpe", "Wohnzimmerlampe", "Kinderlampe",
          "Bürolampe", "Stubenlampe", "Dielenlicht", "Elternschlafzimmer"]

def rooms_all():
    return [(cls, set(terms)) for cls, (_, _, terms) in fav.ROOM_LEXICON.items()]

def assign(fixture):
    fav.scene_members.clear()
    with open(f"{fixture}/get_states.json", encoding="utf-8") as f:
        for s in json.load(f):
            if s["entity_id"].startswith("scene."):
                fav.scene_members[s["entity_id"]] = tuple(s["attributes"].get("entity_id") or ())
    home = fav.map_home(fixture)
    out = {}
    for c in home.controls.values():
        if c.is_auxiliary or not c.name:
            continue
        m = fav.match_room(c.name, rooms_all())
        out[c.name] = m[0] if m else None
    for d in home.devices.values():
        m = fav.match_room(d.name, rooms_all())
        out["device: " + d.name] = m[0] if m else None
    return out

results = {}
for rule, fn in (("favourite", orig), ("decision", stem_score)):
    fav.term_score = fn
    results[rule] = {"probes": {p: (fav.match_room(p, rooms_all()) or [None])[0] for p in PROBES}}
    for fx in sys.argv[1:]:
        results[rule][os.path.basename(fx)] = assign(fx)
print("probe name".ljust(28), "favourite".ljust(14), "decision")
for p in PROBES:
    print(p.ljust(28), str(results["favourite"]["probes"][p]).ljust(14), results["decision"]["probes"][p])
for fx in sys.argv[1:]:
    k = os.path.basename(fx)
    diff = [(n, results["favourite"][k][n], results["decision"][k][n]) for n in results["favourite"][k]
            if results["favourite"][k][n] != results["decision"][k][n]]
    print(f"\n{k}: {len(results['favourite'][k])} named non-auxiliary controls and devices; differing assignments: {len(diff)}")
    for d in diff:
        print("  ", d)
