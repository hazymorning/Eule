"""Minimal RFC 6455 client for the Home Assistant WebSocket API with a timestamped reader thread."""

from __future__ import annotations

import base64
import json
import os
import queue
import socket
import struct
import threading
import time
from typing import Any


class Closed(Exception):
    pass


class Client:
    def __init__(self, host: str, port: int) -> None:
        self.sock = socket.create_connection((host, port), timeout=10)
        self.buf = b""
        self.next_id = 1
        self.inbox: "queue.Queue[tuple[float, Any]]" = queue.Queue()
        self.bytes_in = 0
        key = base64.b64encode(os.urandom(16)).decode()
        self.sock.sendall(
            (
                f"GET /api/websocket HTTP/1.1\r\nHost: {host}:{port}\r\n"
                "Upgrade: websocket\r\nConnection: Upgrade\r\n"
                f"Sec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n"
            ).encode()
        )
        while b"\r\n\r\n" not in self.buf:
            self._fill()
        head, self.buf = self.buf.split(b"\r\n\r\n", 1)
        if b" 101 " not in head.split(b"\r\n", 1)[0]:
            raise Closed(head[:200])
        self.sock.settimeout(None)
        self.closed_at: float | None = None
        self.close_info: str | None = None
        threading.Thread(target=self._read, daemon=True).start()

    def _fill(self) -> None:
        chunk = self.sock.recv(1 << 16)
        if not chunk:
            raise Closed("eof")
        self.buf += chunk

    def _frame(self) -> tuple[int, bytes]:
        while True:
            b = self.buf
            if len(b) >= 2:
                n, off = b[1] & 0x7F, 2
                if n == 126:
                    n, off = (struct.unpack("!H", b[2:4])[0] if len(b) >= 4 else None), 4
                elif n == 127:
                    n, off = (struct.unpack("!Q", b[2:10])[0] if len(b) >= 10 else None), 10
                if n is not None and len(b) >= off + n:
                    self.buf = b[off + n :]
                    return b[0], b[off : off + n]
            self._fill()

    def _read(self) -> None:
        msg = b""
        try:
            while True:
                first, payload = self._frame()
                op = first & 0x0F
                if op == 0x8:
                    code = struct.unpack("!H", payload[:2])[0] if len(payload) >= 2 else None
                    raise Closed(f"close frame code={code} reason={payload[2:].decode(errors='replace')}")
                if op == 0x9:
                    self._send_frame(0xA, payload)
                    continue
                if op == 0xA:
                    continue
                msg += payload
                if not first & 0x80:
                    continue
                self.bytes_in += len(msg)
                t = time.monotonic()
                decoded = json.loads(msg)
                msg = b""
                for m in decoded if isinstance(decoded, list) else [decoded]:
                    self.inbox.put((t, m))
        except (Closed, OSError) as error:
            self.closed_at = time.monotonic()
            self.close_info = str(error)
            self.inbox.put((self.closed_at, {"type": "_closed", "info": str(error)}))

    def _send_frame(self, op: int, payload: bytes) -> None:
        n = len(payload)
        head = bytes([0x80 | op])
        if n < 126:
            head += bytes([0x80 | n])
        elif n < 1 << 16:
            head += bytes([0x80 | 126]) + struct.pack("!H", n)
        else:
            head += bytes([0x80 | 127]) + struct.pack("!Q", n)
        mask = os.urandom(4)
        self.sock.sendall(head + mask + bytes(c ^ mask[i % 4] for i, c in enumerate(payload)))

    def send(self, message: dict[str, Any]) -> tuple[int, float]:
        if message.get("type") != "auth":
            message = {**message, "id": self.next_id}
            self.next_id += 1
        t = time.monotonic()
        self._send_frame(0x1, json.dumps(message).encode())
        return message.get("id", 0), t

    def take(self, timeout: float) -> tuple[float, Any] | None:
        try:
            return self.inbox.get(timeout=timeout)
        except queue.Empty:
            return None

    def wait_result(self, msg_id: int, timeout: float = 30) -> tuple[float, Any, list]:
        others = []
        end = time.monotonic() + timeout
        while (left := end - time.monotonic()) > 0:
            item = self.take(left)
            if item is None:
                break
            t, m = item
            if m.get("type") == "result" and m.get("id") == msg_id:
                return t, m, others
            others.append(item)
        raise TimeoutError(msg_id)

    def auth(self, token: str) -> dict[str, Any]:
        t, m = self.take(10)
        assert m["type"] == "auth_required", m
        self.send({"type": "auth", "access_token": token})
        t, m = self.take(10)
        return m
