"""REST and WebSocket access to a Home Assistant instance, standard library only."""

from __future__ import annotations

import base64
import contextlib
import json
import os
import socket
import struct
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid
from typing import Any, Self

# RFC 6455: frame opcodes and flags, and the two bytes that start every frame. A length of 126 or 127
# in the second byte means the real length follows in 2 or 8 bytes.
TEXT, CLOSE, PING, PONG = 0x1, 0x8, 0x9, 0xA
FINAL, MASKED = 0x80, 0x80
START = struct.Struct("!BB")
LENGTH_16, LENGTH_64 = 126, 127
EXTENDED_LENGTHS = {LENGTH_16: struct.Struct("!H"), LENGTH_64: struct.Struct("!Q")}


class HomeAssistantError(Exception):
    pass


class Rest:
    def __init__(self, address: str, access_token: str | None = None) -> None:
        self.address = address.rstrip("/")
        self.access_token = access_token

    def request(self, method: str, path: str, data: bytes | None = None, content_type: str | None = None, *,
                timeout: float = 30) -> Any:
        headers = {"Content-Type": content_type} if content_type else {}
        if self.access_token:
            headers["Authorization"] = f"Bearer {self.access_token}"
        request = urllib.request.Request(self.address + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=timeout) as response:
                payload = response.read()
                if response.headers.get_content_type() == "application/json":
                    return json.loads(payload or b"null")
                return payload
        except urllib.error.HTTPError as error:
            detail = error.read().decode(errors="replace")
            raise HomeAssistantError(f"{method} {path}: {error.code} {detail}") from None

    def get(self, path: str, *, timeout: float = 30) -> Any:
        return self.request("GET", path, timeout=timeout)

    def post(self, path: str, body: Any) -> Any:
        return self.request("POST", path, json.dumps(body).encode(), "application/json")

    def post_form(self, path: str, form: dict[str, str]) -> Any:
        return self.request("POST", path, urllib.parse.urlencode(form).encode(), "application/x-www-form-urlencoded")

    def delete(self, path: str) -> Any:
        return self.request("DELETE", path)

    def upload(self, path: str, field: str, filename: str, data: bytes, mime: str) -> Any:
        boundary = uuid.uuid4().hex
        body = (
            f'--{boundary}\r\nContent-Disposition: form-data; name="{field}"; '
            f'filename="{filename}"\r\nContent-Type: {mime}\r\n\r\n'
        ).encode() + data + f"\r\n--{boundary}--\r\n".encode()
        return self.request("POST", path, body, f"multipart/form-data; boundary={boundary}")


class WebSocket:
    """The Home Assistant WebSocket API over a minimal RFC 6455 client."""

    def __init__(self, address: str, access_token: str, timeout: float = 30) -> None:
        parts = urllib.parse.urlsplit(address)
        self._socket = socket.create_connection((parts.hostname, parts.port), timeout=timeout)
        self._buffer = b""
        self._next_id = 1
        self._pending: list[dict[str, Any]] = []
        key = base64.b64encode(os.urandom(16)).decode()
        self._socket.sendall(
            (
                f"GET /api/websocket HTTP/1.1\r\nHost: {parts.netloc}\r\n"
                "Upgrade: websocket\r\nConnection: Upgrade\r\n"
                f"Sec-WebSocket-Key: {key}\r\nSec-WebSocket-Version: 13\r\n\r\n"
            ).encode(),
        )
        while b"\r\n\r\n" not in self._buffer:
            self._fill()
        head, self._buffer = self._buffer.split(b"\r\n\r\n", 1)
        if b" 101 " not in head.split(b"\r\n", 1)[0]:
            raise HomeAssistantError(f"WebSocket upgrade refused: {head[:200]!r}")
        if self.receive()["type"] != "auth_required":
            raise HomeAssistantError("Unexpected WebSocket greeting")
        self.send({"type": "auth", "access_token": access_token})
        reply = self.receive()
        if reply["type"] != "auth_ok":
            raise HomeAssistantError(f"WebSocket authentication failed: {reply}")

    def __enter__(self) -> Self:
        return self

    def __exit__(self, *_: object) -> None:
        self.close()

    def close(self) -> None:
        with contextlib.suppress(OSError):
            self._send_frame(CLOSE, b"")
        self._socket.close()

    def _fill(self) -> None:
        chunk = self._socket.recv(65536)
        if not chunk:
            raise HomeAssistantError("WebSocket closed by Home Assistant")
        self._buffer += chunk

    def _frame(self) -> tuple[int, bytes]:
        """Take one whole frame from the buffer; a timeout leaves the buffer intact."""
        while (frame := self._whole_frame()) is None:
            self._fill()
        return frame

    def _whole_frame(self) -> tuple[int, bytes] | None:
        buffer = self._buffer
        if len(buffer) < START.size:
            return None
        first, second = START.unpack_from(buffer)
        length, offset = second & ~MASKED, START.size
        if extended := EXTENDED_LENGTHS.get(length):
            if len(buffer) < offset + extended.size:
                return None
            (length,) = extended.unpack_from(buffer, offset)
            offset += extended.size
        if len(buffer) < offset + length:
            return None
        self._buffer = buffer[offset + length :]
        return first, buffer[offset : offset + length]

    def _send_frame(self, opcode: int, payload: bytes) -> None:
        length = len(payload)
        if length < LENGTH_16:
            header = START.pack(FINAL | opcode, MASKED | length)
        elif length < 1 << 16:
            header = START.pack(FINAL | opcode, MASKED | LENGTH_16) + EXTENDED_LENGTHS[LENGTH_16].pack(length)
        else:
            header = START.pack(FINAL | opcode, MASKED | LENGTH_64) + EXTENDED_LENGTHS[LENGTH_64].pack(length)
        mask = os.urandom(4)
        masked = bytes(byte ^ mask[index % 4] for index, byte in enumerate(payload))
        self._socket.sendall(header + mask + masked)

    def send(self, message: dict[str, Any]) -> None:
        self._send_frame(TEXT, json.dumps(message).encode())

    def receive(self, timeout: float | None = None) -> dict[str, Any]:
        """Return the next message, or raise TimeoutError."""
        if self._pending:
            return self._pending.pop(0)
        self._socket.settimeout(timeout if timeout is not None else 60)
        message = b""
        while True:
            first, payload = self._frame()
            opcode = first & 0x0F
            if opcode == CLOSE:
                raise HomeAssistantError("WebSocket closed by Home Assistant")
            if opcode == PING:
                self._send_frame(PONG, payload)
                continue
            if opcode == PONG:
                continue
            message += payload
            if first & FINAL:
                break
        decoded = json.loads(message)
        if isinstance(decoded, list):
            self._pending.extend(decoded[1:])
            return decoded[0]
        return decoded

    def command(self, message: dict[str, Any], timeout: float = 60) -> Any:
        """Send a command and return its result, keeping events for later reads."""
        message_id = self._next_id
        self._next_id += 1
        self.send({**message, "id": message_id})
        deadline = time.monotonic() + timeout
        held = []
        try:
            while True:
                reply = self.receive(max(deadline - time.monotonic(), 0.1))
                if reply.get("id") == message_id and reply.get("type") == "result":
                    if not reply["success"]:
                        raise HomeAssistantError(f"{message['type']}: {reply['error']}")
                    return reply["result"]
                held.append(reply)
        finally:
            self._pending = held + self._pending

    def call_service(self, service: str, entity_id: str | None = None, data: dict[str, Any] | None = None,
                     *, return_response: bool = False) -> Any:
        """Call a service as the frontend does, with the entity as its target."""
        domain, name = service.split(".", 1)
        message = {"type": "call_service", "domain": domain, "service": name, "service_data": data or {}}
        if entity_id:
            message["target"] = {"entity_id": entity_id}
        if return_response:
            message["return_response"] = True
        return self.command(message)

    def subscribe(self, message: dict[str, Any]) -> int:
        """Start a subscription and return the id its events carry."""
        message_id = self._next_id
        self.command(message)
        return message_id

    def events(self, subscription: int, timeout: float) -> list[dict[str, Any]]:
        """Collect the events of a subscription that arrive within the timeout."""
        found: list[dict[str, Any]] = []
        rest: list[dict[str, Any]] = []

        def sort(message: dict[str, Any]) -> None:
            if message.get("id") == subscription and message.get("type") == "event":
                found.append(message["event"])
            else:
                rest.append(message)

        pending, self._pending = self._pending, []
        for message in pending:
            sort(message)
        deadline = time.monotonic() + timeout
        while (remaining := deadline - time.monotonic()) > 0:
            try:
                sort(self.receive(remaining))
            except TimeoutError:
                break
        self._pending = rest
        return found
