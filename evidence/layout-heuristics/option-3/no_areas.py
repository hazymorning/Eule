"""The literal case of the brief: the grown instance with every area removed."""
import sys
from dataclasses import replace
sys.path.insert(0, sys.argv[2])
import selfsetup as s

home = s.map_home(sys.argv[1])
home.rooms = []
for d in home.devices.values():
    d.room = None
for k, c in list(home.controls.items()):
    home.controls[k] = replace(c, room=None)
with open(f"{sys.argv[1]}/get_states.json", encoding="utf-8") as f:
    import json
    for st in json.load(f):
        if st["entity_id"].startswith("scene."):
            s.scene_members[st["entity_id"]] = tuple(st["attributes"].get("entity_id") or ())
layout, proposal, coverage = s.self_setup(home)
print(f"coverage by area={coverage:.2f}")
for p in proposal:
    print(f"   {p['name']}: " + ", ".join(c.name for c in p["cards"]))
