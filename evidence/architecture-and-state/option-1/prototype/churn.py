import json, sys, time, collections
from wsclient import Client
c = Client(sys.argv[1], int(sys.argv[2])); tok = json.load(open(sys.argv[3]))["access_token"]
assert c.auth(tok)["type"] == "auth_ok"
mid, _ = c.send({"type": "supported_features", "features": {"coalesce_messages": 1}}); c.wait_result(mid)
sub, _ = c.send({"type": "subscribe_entities"}); c.wait_result(sub); c.take(5)
frames0 = c.bytes_in; per = collections.Counter(); events = 0; end = time.monotonic() + 30
while (left := end - time.monotonic()) > 0:
    item = c.take(left)
    if item is None: break
    m = item[1]
    if m.get("type") == "event" and m.get("id") == sub:
        events += 1
        for eid in m["event"].get("c", {}): per[eid] += 1
print(f"30 s idle: {events} change events, {sum(per.values())} entity changes, {len(per)} distinct entities, {c.bytes_in - frames0} bytes")
print("top:", per.most_common(5))
