"""Reference model of the app's update flow: check, download (resumable), verify.
Mirrors the Kotlin design in option-3.md so its rules can be exercised against a local manifest."""
import hashlib, json, os, sys, urllib.parse, urllib.request, urllib.error

MAX_MANIFEST = 16 * 1024
MAX_APK = 64 * 1024 * 1024

class Failed(Exception):
    def __init__(self, reason): super().__init__(reason); self.reason = reason

def fetch_manifest(address):
    try:
        with urllib.request.urlopen(address, timeout=15) as r:
            body = r.read(MAX_MANIFEST + 1)
            final = r.geturl()
    except urllib.error.HTTPError as e:
        raise Failed(f"manifest_http_{e.code}")
    except OSError:
        raise Failed("offline")
    if len(body) > MAX_MANIFEST: raise Failed("manifest_too_large")
    try:
        m = json.loads(body)
        keys = {"versionCode": int, "versionName": str, "apk": str, "size": int, "sha256": str, "minSdk": int}
        for k, t in keys.items():
            if not isinstance(m.get(k), t): raise ValueError(k)
        if len(m["sha256"]) != 64 or not 0 < m["size"] <= MAX_APK: raise ValueError("sha256/size")
    except ValueError:
        raise Failed("manifest_malformed")
    m["apk"] = urllib.parse.urljoin(final, m["apk"])
    if urllib.parse.urlparse(m["apk"]).scheme not in ("https", "http"): raise Failed("manifest_malformed")
    return m

def decide(m, installed_code, sdk):
    if m["versionCode"] <= installed_code: return "up_to_date"
    if m["minSdk"] > sdk: return "not_for_this_phone"
    return "available"

def download(m, path):
    have = os.path.getsize(path) if os.path.exists(path) else 0
    if have > m["size"]: os.remove(path); have = 0
    if have < m["size"]:
        req = urllib.request.Request(m["apk"], headers={"Range": f"bytes={have}-"} if have else {})
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                if have and r.status != 206: have = 0  # server ignored Range: start over
                with open(path, "ab" if have else "wb") as f:
                    while chunk := r.read(64 * 1024):
                        have += len(chunk)
                        if have > m["size"]: raise Failed("apk_larger_than_manifest")
                        f.write(chunk)
        except urllib.error.HTTPError as e:
            raise Failed(f"apk_http_{e.code}")
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(1 << 16): h.update(chunk)
    if os.path.getsize(path) != m["size"]: raise Failed("apk_incomplete")
    if h.hexdigest() != m["sha256"].lower():
        os.remove(path); raise Failed("apk_checksum_mismatch")
    return path
