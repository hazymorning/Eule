"""Scenarios against a local manifest server: the sandbox stand-in for acceptance 10."""
import functools, http.server, json, os, re, shutil, subprocess, sys, threading
sys.path.insert(0, os.path.dirname(__file__)); import client
W = sys.argv[1]; BT = "/opt/android-sdk/build-tools/37.0.0"
SRV = os.path.join(W, "srv"); shutil.rmtree(SRV, ignore_errors=True); os.makedirs(SRV)
state = {"cut_once": False, "ignore_range": False}

class H(http.server.SimpleHTTPRequestHandler):
    def log_message(self, *a): pass
    def do_GET(self):
        if self.path.startswith("/hop/"):  # cross-host redirect like github.com -> release-assets
            self.send_response(302); self.send_header("Location", "http://127.0.0.2:%d/%s" % (PORT, self.path[5:])); self.end_headers(); return
        p = os.path.join(SRV, self.path.lstrip("/"))
        if not os.path.isfile(p): self.send_error(404); return
        data = open(p, "rb").read(); start = 0
        rng = self.headers.get("Range")
        if rng and not state["ignore_range"]:
            start = int(re.match(r"bytes=(\d+)-", rng).group(1))
            self.send_response(206); self.send_header("Content-Range", f"bytes {start}-{len(data)-1}/{len(data)}")
        else: self.send_response(200)
        body = data[start:]; self.send_header("Content-Length", str(len(body))); self.end_headers()
        if state["cut_once"] and p.endswith(".apk"):
            state["cut_once"] = False; self.wfile.write(body[: len(body) // 3]); self.wfile.flush()
            self.connection.shutdown(2); return
        self.wfile.write(body)

srv = http.server.ThreadingHTTPServer(("0.0.0.0", 0), H); PORT = srv.server_address[1]
threading.Thread(target=srv.serve_forever, daemon=True).start()
base = f"http://127.0.0.1:{PORT}/"
shutil.copy(os.path.join(W, "signed-a.apk"), os.path.join(SRV, "Zuhause-0.0.1.apk"))
def manifest(**over):
    out = subprocess.run([sys.executable, os.path.join(os.path.dirname(__file__), "make_manifest.py"), os.path.join(SRV, "Zuhause-0.0.1.apk"), base, BT + "/aapt2"], capture_output=True, text=True, check=True).stdout
    m = json.loads(out); m.update(over); open(os.path.join(SRV, "update.json"), "w").write(json.dumps(m)); return m
def signer(apk):
    out = subprocess.run([BT + "/apksigner", "verify", "--print-certs", apk], capture_output=True, text=True, check=True).stdout
    return re.search(r"certificate SHA-256 digest: (\w+)", out).group(1)
def archive_code(apk):
    return int(re.search(r"versionCode='(\d+)'", subprocess.run([BT + "/aapt2", "dump", "badging", apk], capture_output=True, text=True).stdout).group(1))
INSTALLED_SIGNER = signer(os.path.join(W, "signed-a.apk"))

def run(name, installed=0, sdk=29, setup=lambda: None, address=None):
    dest = os.path.join(W, "dl.apk")
    if os.path.exists(dest) and name != "resume after cut (2nd attempt)": os.remove(dest)
    setup()
    try:
        m = client.fetch_manifest(address or base + "update.json")
        d = client.decide(m, installed, sdk)
        if d != "available": print(f"{name:42} -> {d}"); return
        client.download(m, dest)
        if archive_code(dest) != m["versionCode"]: raise client.Failed("archive_version_mismatch")
        if signer(dest) != INSTALLED_SIGNER: raise client.Failed("archive_signer_mismatch")
        print(f"{name:42} -> ready to install ({m['versionName']}, {m['size']} B, sha256 ok, signer ok)")
    except client.Failed as e:
        print(f"{name:42} -> failed: {e.reason}")

m = manifest(); print("manifest:", json.dumps(m))
run("newer version in local manifest")
run("same version installed", installed=1)
run("minSdk above the phone", setup=lambda: manifest(minSdk=99))
manifest()
run("apk served after cross-host redirect", setup=lambda: manifest(apk=f"http://127.0.0.1:{PORT}/hop/Zuhause-0.0.1.apk"))
manifest()
state["cut_once"] = True
run("resume after cut (1st attempt)")
run("resume after cut (2nd attempt)")
run("checksum mismatch", setup=lambda: manifest(sha256="0" * 64))
run("size larger than manifest", setup=lambda: manifest(size=1000))
run("manifest names higher code than archive", setup=lambda: manifest(versionCode=2))
def other_key():
    shutil.copy(os.path.join(W, "signed-b.apk"), os.path.join(SRV, "Zuhause-0.0.1.apk")); manifest()
run("apk signed with another key", setup=other_key)
shutil.copy(os.path.join(W, "signed-a.apk"), os.path.join(SRV, "Zuhause-0.0.1.apk")); manifest()
run("manifest missing (404)", address=base + "missing.json")
open(os.path.join(SRV, "bad.json"), "w").write("{\"versionCode\": \"7\"}")
run("manifest malformed", address=base + "bad.json")
run("update address unreachable", address="http://127.0.0.1:9/update.json")
