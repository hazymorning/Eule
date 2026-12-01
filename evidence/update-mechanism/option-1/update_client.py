"""Prototype of the update check, download and verification (option 1).

Mirrors the proposed Kotlin in app/src/main/kotlin/.../update one to one, so the logic can be
exercised without an emulator: the manifest is the GitHub "latest release" JSON (or a file in that
shape at a configured address), the checksum is the asset's `digest`, the download resumes with
Range from a partial file named after the digest, and the archive check reads package name and
version code (aapt2 stands in for PackageManager.getPackageArchiveInfo).
"""

import hashlib
import ipaddress
import json
import os
import re
import subprocess
import urllib.error
import urllib.parse
import urllib.request
from dataclasses import dataclass

PACKAGE = "io.github.hazymorning.zuhause"
API_VERSION = "2026-03-10"
TAG = re.compile(r"^v(\d+)\.(\d+)\.(\d+)$")
INSTALLED = re.compile(r"^(\d+)\.(\d+)\.(\d+)(-.+)?$")
DIGEST = re.compile(r"^sha256:([0-9a-f]{64})$")
CHUNK = 64 * 1024


@dataclass(frozen=True)
class Manifest:
    version_name: str
    apk_url: str
    size: int
    sha256: str


class ManifestError(Exception):
    pass


class NotVerified(Exception):
    pass


class Incomplete(Exception):
    pass


def is_local(host):
    try:
        address = ipaddress.ip_address(host.strip("[]"))
    except ValueError:
        return False
    return address.is_loopback or address.is_private


def allowed(url):
    parts = urllib.parse.urlsplit(url)
    return parts.scheme == "https" or (parts.scheme == "http" and is_local(parts.hostname or ""))


def parse_manifest(body):
    release = json.loads(body)
    match = TAG.match(release.get("tag_name", ""))
    if release.get("draft") or release.get("prerelease") or not match:
        raise ManifestError("not a plain published release: %r" % release.get("tag_name"))
    apks = [a for a in release.get("assets", []) if a.get("name", "").endswith(".apk")]
    if len(apks) != 1:
        raise ManifestError("expected exactly one .apk asset, found %d" % len(apks))
    asset = apks[0]
    digest = DIGEST.match(asset.get("digest") or "")
    if not digest:
        raise ManifestError("asset has no sha256 digest")
    url = asset.get("browser_download_url", "")
    if not allowed(url):
        raise ManifestError("download address not allowed: %s" % url)
    return Manifest(release["tag_name"][1:], url, int(asset["size"]), digest.group(1))


def is_newer(release_name, installed_name):
    release = tuple(int(x) for x in TAG.match("v" + release_name).groups())
    installed = INSTALLED.match(installed_name)
    if not installed:
        return False
    base = tuple(int(x) for x in installed.groups()[:3])
    # A suffixed build (0.1.0-gate0, 1.0.0-rc.2) sorts below the plain release of the same numbers.
    return release > base or (release == base and installed.group(4) is not None)


def request(url, headers=None):
    req = urllib.request.Request(url, headers={"User-Agent": "Zuhause-prototype", **(headers or {})})
    return urllib.request.urlopen(req, timeout=30)


def check(address, installed_name):
    """Returns ('up_to_date', None) or ('newer', Manifest). Raises on an unreachable address."""
    if not allowed(address):
        raise ManifestError("update address not allowed: %s" % address)
    try:
        with request(address, {"Accept": "application/vnd.github+json",
                               "X-GitHub-Api-Version": API_VERSION}) as response:
            manifest = parse_manifest(response.read())
    except urllib.error.HTTPError as error:
        if error.code == 404:
            return "up_to_date", None
        raise
    return ("newer", manifest) if is_newer(manifest.version_name, installed_name) else ("up_to_date", None)


def download(manifest, directory, log):
    """Downloads into <digest>.part, resuming from what is there, and returns the verified <digest>.apk."""
    os.makedirs(directory, exist_ok=True)
    done = os.path.join(directory, manifest.sha256 + ".apk")
    part = os.path.join(directory, manifest.sha256 + ".part")
    for name in os.listdir(directory):
        if not name.startswith(manifest.sha256):
            os.remove(os.path.join(directory, name))
    if not os.path.exists(done):
        offset = os.path.getsize(part) if os.path.exists(part) else 0
        headers = {"Range": "bytes=%d-" % offset} if offset else {}
        with request(manifest.apk_url, headers) as response:
            if offset and response.status != 206:
                offset = 0
            log("GET status %d, resuming at %d" % (response.status, offset))
            with open(part, "r+b" if offset else "wb") as out:
                out.seek(offset)
                out.truncate()
                while chunk := response.read(CHUNK):
                    out.write(chunk)
        # Only the manifest's size makes a part complete: a cut transfer can end like a finished one.
        received = os.path.getsize(part)
        if received < manifest.size:
            raise Incomplete("%d of %d bytes, kept for the next attempt" % (received, manifest.size))
        os.replace(part, done)
    verify(manifest, done)
    return done


def verify(manifest, path):
    size = os.path.getsize(path)
    sha = hashlib.sha256()
    with open(path, "rb") as file:
        while chunk := file.read(CHUNK):
            sha.update(chunk)
    if size != manifest.size or sha.hexdigest() != manifest.sha256:
        os.remove(path)
        raise NotVerified("size %d/%d, sha256 %s" % (size, manifest.size,
                                                    "matches" if sha.hexdigest() == manifest.sha256 else "differs"))


def check_archive(path, installed_code, aapt2):
    """Stand-in for getPackageArchiveInfo(path, 0): package name and version code."""
    badging = subprocess.run([aapt2, "dump", "badging", path], capture_output=True, text=True, check=True).stdout
    found = re.search(r"package: name='([^']+)' versionCode='(\d+)' versionName='([^']*)'", badging)
    name, code, version_name = found.group(1), int(found.group(2)), found.group(3)
    if name != PACKAGE:
        raise NotVerified("package %s" % name)
    if code <= installed_code:
        raise NotVerified("versionCode %d is not above the installed %d" % (code, installed_code))
    return name, code, version_name
