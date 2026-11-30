"""Standard-library access to a throwaway Home Assistant: REST with a chosen Host header, a tiny WebSocket."""

from __future__ import annotations

import base64
import json
import os
import socket
import struct
import urllib.error
import urllib.parse
import urllib.request
from typing import Any

PORT = int(os.environ.get("PROBE_PORT", "8133"))
BASE = f"http://127.0.0.1:{PORT}"
USERNAME = "owner"
PASSWORD = "probe-test-password"


def request(method: str, path: str, *, body: Any = None, form: dict[str, str] | None = None,
            host: str | None = None, token: str | None = None, timeout: float = 15) -> tuple[int, Any]:
    """One request to the probe instance. `host` sets the Host header, i.e. the address the app would have used."""
    headers = {}
    data = None
    if host:
        headers["Host"] = host
    if token:
        headers["Authorization"] = f"Bearer {token}"
    if form is not None:
        data = urllib.parse.urlencode(form).encode()
        headers["Content-Type"] = "application/x-www-form-urlencoded"
    elif body is not None:
        data = json.dumps(body).encode()
        headers["Content-Type"] = "application/json"
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=timeout) as response:
            return response.status, _decode(response.read())
    except urllib.error.HTTPError as error:
        return error.code, _decode(error.read())


def _decode(payload: bytes) -> Any:
    try:
        return json.loads(payload or b"null")
    except ValueError:
        return payload.decode(errors="replace")[:200]


class WebSocket:
    """Minimal RFC 6455 client: text frames only, enough for the auth phase and a few commands."""

    def __init__(self, host: str = "127.0.0.1", port: int = PORT, timeout: float = 10) -> None:
        self.sock = socket.create_connection((host, port), timeout=timeout)
        key = base64.b64encode(os.urandom(16)).decode()
        self.sock.sendall((f"GET /api/websocket HTTP/1.1\r\nHost: {host}:{port}\r\nUpgrade: websocket\r\n"
                           f"Connection: Upgrade\r\nSec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n").encode())
        response = b""
        while b"\r\n\r\n" not in response:
            response += self.sock.recv(1)
        if b" 101 " not in response.split(b"\r\n", 1)[0]:
            raise OSError(response.decode(errors="replace"))
        self.next_id = 1

    def send(self, message: dict) -> None:
        payload = json.dumps(message).encode()
        header = bytes([0x81])
        length = len(payload)
        if length < 126:
            header += bytes([0x80 | length])
        elif length < 65536:
            header += bytes([0x80 | 126]) + struct.pack("!H", length)
        else:
            header += bytes([0x80 | 127]) + struct.pack("!Q", length)
        mask = os.urandom(4)
        self.sock.sendall(header + mask + bytes(b ^ mask[i % 4] for i, b in enumerate(payload)))

    def _read_exact(self, n: int) -> bytes:
        data = b""
        while len(data) < n:
            chunk = self.sock.recv(n - len(data))
            if not chunk:
                raise ConnectionError("socket closed by server")
            data += chunk
        return data

    def receive(self) -> dict | str:
        """Next text message as dict, or 'close:<code>' when the server closes."""
        while True:
            first, second = self._read_exact(2)
            opcode = first & 0x0F
            length = second & 0x7F
            if length == 126:
                length = struct.unpack("!H", self._read_exact(2))[0]
            elif length == 127:
                length = struct.unpack("!Q", self._read_exact(8))[0]
            payload = self._read_exact(length)
            if opcode == 0x1:
                return json.loads(payload)
            if opcode == 0x8:
                code = struct.unpack("!H", payload[:2])[0] if len(payload) >= 2 else None
                return f"close:{code}"
            if opcode == 0x9:  # ping: answer with pong
                self.sock.sendall(bytes([0x8A, 0x80 | len(payload)]) + b"\0\0\0\0" + payload)

    def command(self, message: dict) -> dict:
        message = {"id": self.next_id, **message}
        self.next_id += 1
        self.send(message)
        while True:
            reply = self.receive()
            if isinstance(reply, str) or reply.get("id") == message["id"]:
                return reply  # type: ignore[return-value]

    def close(self) -> None:
        self.sock.close()
