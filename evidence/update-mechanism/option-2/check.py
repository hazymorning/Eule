"""Mirror of the proposed UpdateCheck/UpdateDownload logic, for the local-manifest scenario."""
import hashlib, json, sys, urllib.request, urllib.parse

INSTALLED_VERSION_CODE = 1

def fetch_manifest(address):
    with urllib.request.urlopen(address, timeout=10) as r:
        final_url = r.geturl()  # after redirects; relative apk resolves against the address, see note
        data = json.loads(r.read())
    m = {"versionCode": int(data["versionCode"]), "versionName": str(data["versionName"]),
         "apk": urllib.parse.urljoin(address, data["apk"]), "sha256": str(data["sha256"]).lower()}
    if len(m["sha256"]) != 64 or any(c not in "0123456789abcdef" for c in m["sha256"]):
        raise ValueError("sha256 malformed")
    return m

def download_verified(m, sink):
    h = hashlib.sha256(); n = 0
    with urllib.request.urlopen(m["apk"], timeout=30) as r:
        length = int(r.headers.get("Content-Length", "-1"))
        while chunk := r.read(64 * 1024):
            h.update(chunk); sink.write(chunk); n += len(chunk)
    if length >= 0 and n != length:
        raise IOError(f"truncated {n}/{length}")
    if h.hexdigest() != m["sha256"]:
        raise ValueError(f"checksum mismatch {h.hexdigest()} != {m['sha256']}")
    return n

def run(address):
    try:
        m = fetch_manifest(address)
    except Exception as e:
        return f"CheckFailed({type(e).__name__}: {e})"
    if m["versionCode"] <= INSTALLED_VERSION_CODE:
        return f"UpToDate(installed={INSTALLED_VERSION_CODE}, manifest={m['versionCode']})"
    import io
    sink = io.BytesIO()
    try:
        n = download_verified(m, sink)
    except Exception as e:
        return f"Available({m['versionName']}) -> DownloadFailed({type(e).__name__}: {e}); session abandoned"
    return f"Available({m['versionName']}) -> Verified({n} bytes, {m['apk']}) -> commit session"

if __name__ == "__main__":
    for a in sys.argv[1:]:
        print(a, "=>", run(a))
