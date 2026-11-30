"""Ask the probe instance what it announces on the local network: one DNS-SD browse for
_home-assistant._tcp.local, sent as an RFC 6762 6.7 one-shot query, so the answer comes back unicast.
This is what NsdManager sees on the phone (service name, SRV host and port, TXT properties)."""

from __future__ import annotations

import socket
import struct
import sys

TARGET = sys.argv[1] if len(sys.argv) > 1 else "172.17.0.4"
SERVICE = "_home-assistant._tcp.local"
TYPES = {1: "A", 12: "PTR", 16: "TXT", 28: "AAAA", 33: "SRV", 47: "NSEC"}


def encode_name(name: str) -> bytes:
    return b"".join(bytes([len(p)]) + p.encode() for p in name.split(".") if p) + b"\0"


def read_name(data: bytes, offset: int) -> tuple[str, int]:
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
            return ".".join(labels), (end if jumped else offset + 1)
        labels.append(data[offset + 1:offset + 1 + length].decode(errors="replace"))
        offset += 1 + length


query = struct.pack("!HHHHHH", 0x1234, 0, 1, 0, 0, 0) + encode_name(SERVICE) + struct.pack("!HH", 12, 1)
sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
sock.settimeout(3)
sock.sendto(query, (TARGET, 5353))
data, sender = sock.recvfrom(9000)
_, flags, qd, an, ns, ar = struct.unpack("!HHHHHH", data[:12])
offset = 12
for _ in range(qd):
    _, offset = read_name(data, offset)
    offset += 4
print(f"answer from {sender[0]}:{sender[1]}, {an} answers, {ar} additional")
for _ in range(an + ns + ar):
    name, offset = read_name(data, offset)
    rtype, _, ttl, length = struct.unpack("!HHIH", data[offset:offset + 10])
    offset += 10
    rdata = data[offset:offset + length]
    if rtype == 12:
        value = read_name(data, offset)[0]
    elif rtype == 33:
        priority, weight, port = struct.unpack("!HHH", rdata[:6])
        value = f"{read_name(data, offset + 6)[0]} port {port}"
    elif rtype == 16:
        items, i = [], 0
        while i < len(rdata):
            items.append(rdata[i + 1:i + 1 + rdata[i]].decode(errors="replace"))
            i += 1 + rdata[i]
        value = "\n      " + "\n      ".join(items)
    elif rtype == 1:
        value = socket.inet_ntoa(rdata)
    elif rtype == 28:
        value = socket.inet_ntop(socket.AF_INET6, rdata)
    else:
        value = rdata.hex()
    offset += length
    print(f"  {TYPES.get(rtype, rtype):<5} {name}  ttl {ttl}: {value}")
