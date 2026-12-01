"""Runs the option 1 prototype scenarios against a local release and the real GitHub API.

Usage: python3 -I scenarios.py <apk> <aapt2> <work directory>
"""

import os
import shutil
import sys
import urllib.error

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

import local_release  # noqa: E402
import update_client as update  # noqa: E402

apk, aapt2, work = sys.argv[1], sys.argv[2], sys.argv[3]
shutil.rmtree(work, ignore_errors=True)
os.makedirs(work)


def log(message):
    print("    " + message)


def scenario(title):
    print("\n" + title)


release_dir = os.path.join(work, "release")
downloads = os.path.join(work, "cache", "update")
faults = local_release.Faults()
server = local_release.serve(release_dir, faults, lambda m: log("server: " + m))
base = "http://127.0.0.1:%d" % server.server_port
address = "%s/repos/%s/releases/latest" % (base, local_release.OWNER_REPO)
_, built_code, built_name = update.check_archive(apk, 0, aapt2)
print("payload %s: versionCode %d, versionName %s, %d bytes" % (os.path.basename(apk), built_code, built_name,
                                                               os.path.getsize(apk)))

scenario("S1 no published release yet (404): up to date")
os.makedirs(release_dir, exist_ok=True)
log("result: %s" % (update.check(address, "0.1.0-gate0"),))

scenario("S2 version comparison (release tag against installed versionName)")
for release, installed in [("0.1.0", "0.1.0-gate0"), ("1.0.0", "1.0.0-rc.2"), ("1.0.0", "1.0.0"),
                           ("1.0.1", "1.0.0"), ("1.0.0", "1.0.1"), ("1.10.0", "1.9.3"), ("2.0.0", "nightly")]:
    log("release %-6s installed %-11s -> newer: %s" % (release, installed, update.is_newer(release, installed)))

scenario("S3 local manifest names 0.1.0, installed 0.1.0-gate0: noticed, downloaded through a 302, verified")
local_release.write_manifest(release_dir, apk, "0.1.0", base)
state, manifest = update.check(address, "0.1.0-gate0")
log("check: %s %s" % (state, manifest))
path = update.download(manifest, downloads, log)
log("verified: %s" % os.path.basename(path))
try:
    update.check_archive(path, built_code, aapt2)
except update.NotVerified as error:
    log("archive check with installed versionCode %d: refused (%s)" % (built_code, error))
log("archive check with installed versionCode %d: %s" % (built_code - 1,
                                                          update.check_archive(path, built_code - 1, aapt2)))

scenario("S4 transfer cut after 300000 bytes, then resumed with Range")
shutil.rmtree(downloads)
faults.cut_once_after = 300000
try:
    update.download(manifest, downloads, log)
except Exception as error:  # the cut surfaces as an incomplete read
    log("first attempt: %s: %s" % (type(error).__name__, error))
log("left on disk: %s" % sorted((n, os.path.getsize(os.path.join(downloads, n))) for n in os.listdir(downloads)))
path = update.download(manifest, downloads, log)
log("second attempt verified: %s" % os.path.basename(path))

scenario("S5 server ignores Range: the partial file is discarded and the download starts over")
shutil.rmtree(downloads)
faults.cut_once_after = 400000
try:
    update.download(manifest, downloads, log)
except Exception as error:
    log("first attempt: %s" % type(error).__name__)
faults.ignore_range = True
path = update.download(manifest, downloads, log)
faults.ignore_range = False
log("verified after restart: %s" % os.path.basename(path))

scenario("S6 served bytes differ from the manifest's digest: refused, file deleted")
shutil.rmtree(downloads)
data = bytearray(open(apk, "rb").read())
data[len(data) // 2] ^= 0xFF
faults.replace_bytes = bytes(data)
try:
    update.download(manifest, downloads, log)
except update.NotVerified as error:
    log("refused: %s; left on disk: %s" % (error, os.listdir(downloads)))
faults.replace_bytes = None

scenario("S7 manifest shapes that are refused")
import json  # noqa: E402

good = json.load(open(os.path.join(release_dir, "latest.json")))
cases = {
    "no digest (asset uploaded before GitHub computed digests)": lambda r: r["assets"][0].update(digest=None),
    "two .apk assets": lambda r: r["assets"].append(dict(r["assets"][0], name="other.apk")),
    "suffixed tag v1.0.0-rc.1": lambda r: r.update(tag_name="v1.0.0-rc.1"),
    "plain-http download from a public host": lambda r: r["assets"][0].update(
        browser_download_url="http://example.com/Zuhause-0.1.0.apk"),
}
for name, change in cases.items():
    release = json.loads(json.dumps(good))
    change(release)
    try:
        update.parse_manifest(json.dumps(release))
        log("%s: accepted (unexpected)" % name)
    except update.ManifestError as error:
        log("%s: refused (%s)" % (name, error))
log("plain-http update address on a public host allowed: %s" % update.allowed("http://example.com/latest.json"))
log("plain-http update address 10.0.2.2 (emulator's host) allowed: %s" % update.allowed(
    "http://10.0.2.2:8300/repos/hazymorning/Eule/releases/latest"))

scenario("S8 the real repository's releases (api.github.com)")
try:
    log("result: %s" % (update.check("https://api.github.com/repos/hazymorning/Eule/releases/latest",
                                     "0.1.0-gate0"),))
except urllib.error.URLError as error:
    log("unreachable: %s" % error)

server.shutdown()
