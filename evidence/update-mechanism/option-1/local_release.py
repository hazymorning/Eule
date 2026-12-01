"""A local stand-in for a GitHub release, as the emulator run would serve it.

Serves /repos/<owner>/<repo>/releases/latest as the release JSON (404 while there is none),
redirects /<owner>/<repo>/releases/download/<tag>/<name> with 302 to /assets/<name>, as
github.com redirects to release-assets.githubusercontent.com, and serves assets with Range.
Faults for the prototype: cut the first full transfer after N bytes, ignore Range, or serve
other bytes than the manifest names.
"""

import hashlib
import json
import os
import re
import threading
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer

OWNER_REPO = "hazymorning/Eule"


def write_manifest(directory, apk_path, version_name, base_url, asset_name=None):
    asset_name = asset_name or "Zuhause-%s.apk" % version_name
    data = open(apk_path, "rb").read()
    release = {
        "tag_name": "v" + version_name,
        "name": version_name,
        "draft": False,
        "prerelease": False,
        "assets": [{
            "name": asset_name,
            "size": len(data),
            "digest": "sha256:" + hashlib.sha256(data).hexdigest(),
            "content_type": "application/vnd.android.package-archive",
            "browser_download_url": "%s/%s/releases/download/v%s/%s" % (base_url, OWNER_REPO, version_name, asset_name),
        }],
    }
    os.makedirs(os.path.join(directory, "assets"), exist_ok=True)
    with open(os.path.join(directory, "assets", asset_name), "wb") as out:
        out.write(data)
    with open(os.path.join(directory, "latest.json"), "w") as out:
        json.dump(release, out, indent=2)
    return release


class Faults:
    cut_once_after = None
    ignore_range = False
    replace_bytes = None


def serve(directory, faults, log, port=0):
    class Handler(BaseHTTPRequestHandler):
        def log_message(self, *args):
            pass

        def do_GET(self):
            path = self.path.split("?")[0]
            if path == "/repos/%s/releases/latest" % OWNER_REPO:
                latest = os.path.join(directory, "latest.json")
                if not os.path.exists(latest):
                    return self.reply(404, b'{"message":"Not Found","status":"404"}', "application/json")
                return self.reply(200, open(latest, "rb").read(), "application/json")
            download = re.match(r"^/%s/releases/download/[^/]+/([^/]+)$" % OWNER_REPO, path)
            if download:
                self.send_response(302)
                self.send_header("Location", "/assets/%s?token=short-lived" % download.group(1))
                self.send_header("Content-Length", "0")
                self.end_headers()
                log("%s -> 302" % path)
                return None
            asset = re.match(r"^/assets/([^/]+)$", path)
            if asset and os.path.exists(os.path.join(directory, "assets", asset.group(1))):
                return self.asset(os.path.join(directory, "assets", asset.group(1)))
            return self.reply(404, b"", "text/plain")

        def reply(self, status, body, content_type):
            self.send_response(status)
            self.send_header("Content-Type", content_type)
            self.send_header("Content-Length", str(len(body)))
            self.end_headers()
            self.wfile.write(body)
            log("%s -> %d (%d bytes)" % (self.path, status, len(body)))

        def asset(self, file_path):
            data = faults.replace_bytes or open(file_path, "rb").read()
            requested = self.headers.get("Range")
            start = 0
            if requested and not faults.ignore_range:
                start = int(re.match(r"bytes=(\d+)-$", requested).group(1))
            body = data[start:]
            self.send_response(206 if start else 200)
            self.send_header("Accept-Ranges", "bytes")
            self.send_header("Content-Length", str(len(body)))
            if start:
                self.send_header("Content-Range", "bytes %d-%d/%d" % (start, len(data) - 1, len(data)))
            self.end_headers()
            if faults.cut_once_after is not None and not start:
                cut, faults.cut_once_after = faults.cut_once_after, None
                self.wfile.write(body[:cut])
                self.wfile.flush()
                self.connection.shutdown(2)
                log("/assets (Range %s) -> %d, cut after %d of %d bytes" % (requested, 200, cut, len(body)))
                return
            self.wfile.write(body)
            log("/assets (Range %s) -> %d, %d bytes" % (requested, 206 if start else 200, len(body)))

    server = ThreadingHTTPServer(("127.0.0.1", port), Handler)
    threading.Thread(target=server.serve_forever, daemon=True).start()
    return server
