"""One-shot mDNS query for _home-assistant._tcp.local. from an ephemeral port (RFC 6762 6.7).

Standard library only. Prints every record of the answer, decoded.
Usage: python3 -I mdns_probe.py <target-ip> [interface-ip]
target-ip may be 224.0.0.251 (multicast) or a responder's unicast address.
"""

import json
import socket
import struct
import sys
import time

SERVICE = "_home-assistant._tcp.local."
TYPES = {1: "A", 12: "PTR", 16: "TXT", 28: "AAAA", 33: "SRV", 47: "NSEC"}


def encode_name(name: str) -> bytes:
    out = b""
    for label in name.rstrip(".").split("."):
        raw = label.encode()
        out += bytes([len(raw)]) + raw
    return out + b"\x00"


def decode_name(data: bytes, offset: int) -> tuple[str, int]:
    labels, jumped, end = [], False, offset
    while True:
        length = data[offset]
        if length & 0xC0 == 0xC0:
            pointer = struct.unpack("!H", data[offset:offset + 2])[0] & 0x3FFF
            if not jumped:
                end = offset + 2
            offset, jumped = pointer, True
            continue
        if length == 0:
            if not jumped:
                end = offset + 1
            return ".".join(labels) + ".", end
        labels.append(data[offset + 1:offset + 1 + length].decode(errors="replace"))
        offset += 1 + length


def parse(data: bytes) -> list[dict]:
    _, flags, qd, an, ns, ar = struct.unpack("!6H", data[:12])
    offset = 12
    for _ in range(qd):
        _, offset = decode_name(data, offset)
        offset += 4
    records = []
    for section, count in (("answer", an), ("authority", ns), ("additional", ar)):
        for _ in range(count):
            name, offset = decode_name(data, offset)
            rtype, rclass, ttl, length = struct.unpack("!HHIH", data[offset:offset + 10])
            offset += 10
            rdata = data[offset:offset + length]
            record = {"section": section, "name": name, "type": TYPES.get(rtype, rtype), "ttl": ttl,
                      "cache_flush": bool(rclass & 0x8000)}
            if rtype == 12:
                record["target"] = decode_name(data, offset)[0]
            elif rtype == 33:
                priority, weight, port = struct.unpack("!HHH", rdata[:6])
                record.update(port=port, host=decode_name(data, offset + 6)[0])
            elif rtype == 16:
                txt, i = {}, 0
                while i < len(rdata):
                    n = rdata[i]
                    key, _, value = rdata[i + 1:i + 1 + n].decode(errors="replace").partition("=")
                    txt[key] = value
                    i += 1 + n
                record["txt"] = txt
            elif rtype == 1:
                record["address"] = socket.inet_ntop(socket.AF_INET, rdata)
            elif rtype == 28:
                record["address"] = socket.inet_ntop(socket.AF_INET6, rdata)
            records.append(record)
            offset += length
    return records


def main() -> None:
    target = sys.argv[1]
    interface = sys.argv[2] if len(sys.argv) > 2 else None
    query_id = 0x5A17
    # One PTR question; the unicast-response bit (QU) is set in the class field.
    question = encode_name(SERVICE) + struct.pack("!HH", 12, 0x8001)
    packet = struct.pack("!6H", query_id, 0, 1, 0, 0, 0) + question
    sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
    sock.bind(("0.0.0.0", 0))
    if interface:
        sock.setsockopt(socket.IPPROTO_IP, socket.IP_MULTICAST_IF, socket.inet_aton(interface))
    sock.settimeout(1.0)
    started = time.monotonic()
    replies = []
    for attempt in range(3):
        sock.sendto(packet, (target, 5353))
        try:
            while True:
                data, sender = sock.recvfrom(9000)
                replies.append({
                    "from": f"{sender[0]}:{sender[1]}",
                    "after_ms": round((time.monotonic() - started) * 1000),
                    "id_echoed": struct.unpack("!H", data[:2])[0] == query_id,
                    "records": parse(data),
                })
        except TimeoutError:
            pass
        if replies:
            break
    print(json.dumps({"query_from_port": sock.getsockname()[1], "target": target, "replies": replies}, indent=1))


if __name__ == "__main__":
    main()
