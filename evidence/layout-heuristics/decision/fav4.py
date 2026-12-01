"""Favourites before any use at the decision's slot count (4) and caps (2 per room, 2 per type)."""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import fav
fav.FAVOURITE_SLOTS = 4
src = open(fav.__file__, encoding="utf-8").read()
for fixture in sys.argv[1:]:
    fav.scene_members.clear()
    import json
    with open(f"{fixture}/get_states.json", encoding="utf-8") as f:
        for s in json.load(f):
            if s["entity_id"].startswith("scene."):
                fav.scene_members[s["entity_id"]] = tuple(s["attributes"].get("entity_id") or ())
    home = fav.map_home(fixture)
    layout, _, _ = fav.self_setup(home, (), "skip")
    # caps: per room 2, per type 2, camera one slot (E draws it wide, not two slots)
    picked = []
    scored = []
    shown = [r for r in layout if not r["hidden"]]
    for i, room in enumerate(shown):
        rw = (0.5 if room["id"] == fav.MORE else 1.0) / (1 + 0.15 * i)
        for _, g in room["groups"]:
            for c in g:
                if c.hidden_reason or c.unavailable:
                    continue
                w = fav.TYPE_PLAUSIBILITY.get(c.card_type, 0.1); r = rw
                if c.card_type == "Scene" and room["id"] == fav.MORE:
                    w, r = 1.0, 1.0
                if c.card_type == "Light" and len(c.controls) > 1:
                    w += 0.1
                scored.append((w * r, c, room["id"]))
    scored.sort(key=lambda s: -s[0])
    per_room, per_type = {}, {}
    for s, c, rid in scored:
        if len(picked) == 4: break
        if per_room.get(rid, 0) >= 2 or per_type.get(c.card_type, 0) >= 2: continue
        picked.append((round(s, 2), c.name, c.card_type, rid))
        per_room[rid] = per_room.get(rid, 0) + 1; per_type[c.card_type] = per_type.get(c.card_type, 0) + 1
    print(os.path.basename(fixture), picked)
