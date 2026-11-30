"""Synthetic churn for the prototype, built from the grown instance's own entities.

600 messages (one minute at 10 per second): each changes one numeric sensor's value in Home
Assistant's diff format; every 50th message toggles a light instead. Deterministic (seed 7).
"""
import json, random
data = "/tmp/zuhause/architecture-and-state-3/proto/data"
initial = json.load(open(f"{data}/initial.json"))["a"]
sensors = [e for e, s in initial.items() if e.startswith("sensor.") and s["s"].replace(".", "", 1).lstrip("-").isdigit()]
lights = [e for e, s in initial.items() if e.startswith("light.") and s["s"] in ("on", "off")]
random.seed(7)
state = {e: s["s"] for e, s in initial.items()}
events = []
for n in range(600):
    if n % 50 == 49:
        e = random.choice(lights)
        state[e] = "off" if state[e] == "on" else "on"
        plus = {"s": state[e], "c": f"ctx{n}", "lc": 1796000000 + n}
        if state[e] == "on":
            plus["a"] = {"brightness": 180}
        events.append({"at_ms": n * 100, "event": {"c": {e: {"+": plus}}}})
    else:
        e = random.choice(sensors)
        value = float(state[e]) + random.choice((-0.1, 0.1, 0.2, -0.2))
        state[e] = f"{value:.1f}"
        events.append({"at_ms": n * 100, "event": {"c": {e: {"+": {"s": state[e], "c": f"ctx{n}", "lu": 1796000000 + n}}}}})
json.dump(events, open(f"{data}/churn.json", "w"))
print(len(sensors), "numeric sensors,", len(lights), "lights,", len(events), "messages")
