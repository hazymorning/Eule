"""Restart the prototype instance under a live connection and measure what a client sees."""

import json
import subprocess
import sys
import time

from wsclient import Client, Closed

HOST, PORT, TOKENS, CONTAINER = sys.argv[1], int(sys.argv[2]), sys.argv[3], sys.argv[4]
token = json.load(open(TOKENS))["access_token"]


def connect():
    c = Client(HOST, PORT)
    reply = c.auth(token)
    if reply["type"] != "auth_ok":
        raise Closed(reply)
    return c


def snapshot(c):
    mid, _ = c.send({"type": "get_config"})
    _, m, _ = c.wait_result(mid, 10)
    sub, _ = c.send({"type": "subscribe_entities"})
    c.wait_result(sub, 10)
    _, init = c.take(10)
    return m["result"]["state"], len(init["event"]["a"]), sub


c = connect()
state, count, _ = snapshot(c)
print(f"before: state={state} entities={count}")
t0 = time.monotonic()
subprocess.Popen(["docker", "restart", CONTAINER], stdout=subprocess.DEVNULL)
while True:
    item = c.take(60)
    if item and item[1].get("type") == "_closed":
        print(f"+{item[0] - t0:6.2f} s  socket closed: {item[1]['info']}")
        break

attempts = 0
while True:
    attempts += 1
    try:
        c = connect()
        break
    except (OSError, Closed, TimeoutError, TypeError, AssertionError) as error:
        last = type(error).__name__
        time.sleep(0.25)
print(f"+{time.monotonic() - t0:6.2f} s  auth_ok again after {attempts} attempts (last failure {last})")
for kind in ("config/entity_registry/list_for_display", "config/device_registry/list", "config/area_registry/list"):
    mid, _ = c.send({"type": kind})
    _, m, _ = c.wait_result(mid, 10)
    r = m["result"]
    print(f"+{time.monotonic() - t0:6.2f} s  {kind}: {len(r) if isinstance(r, list) else len(r['entities'])} entries")
state, count, sub = snapshot(c)
print(f"+{time.monotonic() - t0:6.2f} s  first snapshot: state={state} entities={count}")
while state != "RUNNING":
    time.sleep(0.5)
    mid, _ = c.send({"type": "get_config"})
    _, m, others = c.wait_result(mid, 10)
    state = m["result"]["state"]
    added = 0
    while others or (item := c.take(0)) is not None:
        if others:
            item = others.pop(0)
        if item[1].get("type") == "event" and item[1].get("id") == sub:
            added += len(item[1]["event"].get("a", {}))
            count += len(item[1]["event"].get("a", {}))
    if added:
        print(f"+{time.monotonic() - t0:6.2f} s  state={state} +{added} entities added, now {count}")
time.sleep(3)
while (item := c.take(0.2)) is not None:
    if item[1].get("type") == "event" and item[1].get("id") == sub:
        count += len(item[1]["event"].get("a", {}))
print(f"+{time.monotonic() - t0:6.2f} s  RUNNING; 3 s later {count} entities")
