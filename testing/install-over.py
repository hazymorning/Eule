"""Installs the signed release over the old app and over the previous own version, then uses it as a person would
against the Home Assistant that testing/home-assistant/start.sh starts: it signs in and taps the example switch."""
import json
import os
import re
import subprocess
import sys
import time
import urllib.parse
import urllib.request
import xml.etree.ElementTree as ET

PACKAGE = os.environ["PACKAGE"]
HA = os.environ["HA_URL"]
HA_ON_DEVICE = "http://10.0.2.2:8123"
USERNAME = os.environ["HA_USERNAME"]
PASSWORD = os.environ["HA_PASSWORD"]
SWITCHABLE = ("light", "switch", "input_boolean", "fan")
# A button that says whether it is on reaches the accessibility tree as a toggle button.
BUTTONS = ("android.widget.Button", "android.widget.ToggleButton")


def run(*args):
    return subprocess.run(["adb", *args], capture_output=True, text=True)


def adb(*args):
    result = run(*args)
    if result.returncode != 0:
        fail(f"adb {' '.join(args)}: {result.stderr.strip()}")
    return result.stdout


def fail(message):
    pid = run("shell", "pidof", PACKAGE).stdout.strip()
    if pid:
        print(run("logcat", "-d", "--pid", pid).stdout, file=sys.stderr)
    print(run("logcat", "-d", "-b", "crash").stdout, file=sys.stderr)
    shown = [" / ".join(filter(None, (node.get("resource-id"), node.get("text"), node.get("content-desc"))))
             for node in screen().iter("node")]
    print("On the screen: " + "; ".join(filter(None, shown)), file=sys.stderr)
    sys.exit(message)


def ha(path, data=None, token=None, form=False):
    request = urllib.request.Request(HA + path)
    if token:
        request.add_header("Authorization", f"Bearer {token}")
    if data is not None:
        request.data = urllib.parse.urlencode(data).encode() if form else json.dumps(data).encode()
        request.add_header("Content-Type", "application/x-www-form-urlencoded" if form else "application/json")
    with urllib.request.urlopen(request, timeout=30) as response:
        return json.load(response)


def ha_token():
    client = HA + "/"
    flow = ha("/auth/login_flow", {"client_id": client, "handler": ["homeassistant", None], "redirect_uri": client})
    done = ha(f"/auth/login_flow/{flow['flow_id']}", {"username": USERNAME, "password": PASSWORD, "client_id": client})
    code = done["result"]
    return ha("/auth/token", {"grant_type": "authorization_code", "code": code, "client_id": client}, form=True)["access_token"]


def screen():
    # A dump that cannot finish leaves no file behind, rather than the last screen.
    run("shell", "rm -f /sdcard/screen.xml; uiautomator dump /sdcard/screen.xml")
    try:
        return ET.fromstring(run("exec-out", "cat", "/sdcard/screen.xml").stdout)
    except ET.ParseError:
        return ET.Element("hierarchy")


def wait(what, find, seconds=120):
    end = time.monotonic() + seconds
    while time.monotonic() < end:
        found = find(screen())
        if found is not None:
            return found
        time.sleep(1)
    fail(f"{what} did not appear within {seconds} s")


def tagged(tag):
    return lambda root: next((node for node in root.iter("node") if node.get("resource-id") == tag), None)


def in_page(root):
    return [node for page in root.iter("node") if page.get("class") == "android.webkit.WebView" for node in page.iter("node")]


def tap(node):
    left, top, right, bottom = map(int, re.findall(r"\d+", node.get("bounds")))
    adb("shell", "input", "tap", str((left + right) // 2), str((top + bottom) // 2))


def start(label):
    # Clearing the log fails on some emulators, so only what comes after this moment counts.
    since = adb("shell", "date +'%m-%d %H:%M:%S.000'").strip()
    adb("shell", "monkey", "-p", PACKAGE, "-c", "android.intent.category.LAUNCHER", "1")
    time.sleep(10)
    crashes = adb("logcat", "-d", "-b", "crash", "-T", since)
    if PACKAGE in crashes:
        fail(f"{label}: the app crashed\n{crashes}")
    if run("shell", "pidof", PACKAGE).returncode != 0:
        fail(f"{label}: the app is not running")
    print(f"{label}: running")


def sign_in():
    tap(wait("the address field", tagged("server-address")))
    adb("shell", "input", "text", HA_ON_DEVICE)
    # The keyboard covers the button below the field, so this connects the way a person would here: with its Go key.
    wait("the connect button", tagged("connect"))
    adb("shell", "input", "keyevent", "KEYCODE_ENTER")

    # A letter typed before the tap has moved the focus would land in the field before.
    for index, text in enumerate((USERNAME, PASSWORD)):
        def field(root):
            found = [node for node in in_page(root) if node.get("class") == "android.widget.EditText"]
            return found[index] if len(found) >= 2 else None

        def focused(root):
            node = field(root)
            return node if node is not None and node.get("focused") == "true" else None

        tap(wait(f"login field {index + 1}", field))
        wait(f"the focus in login field {index + 1}", focused, 30)
        adb("shell", "input", "text", text)
    adb("shell", "input", "keyevent", "KEYCODE_ENTER")


def example_switch(names):
    def find(root):
        return next(
            (node for node in in_page(root)
             if node.get("class") in BUTTONS and {node.get("text"), node.get("content-desc")} & names.keys()),
            None,
        )

    return wait("the example switch with a name from Home Assistant", find)


def switch_it(names, token):
    node = example_switch(names)
    ids = names[node.get("content-desc")] if node.get("content-desc") in names else names[node.get("text")]
    before = {id: ha(f"/api/states/{id}", token=token)["state"] for id in ids}
    tap(node)
    end = time.monotonic() + 30
    while time.monotonic() < end:
        if any(ha(f"/api/states/{id}", token=token)["state"] != state for id, state in before.items()):
            print(f"the example switch switched {', '.join(ids)}")
            return
        time.sleep(1)
    fail(f"tapping the example switch did not switch {', '.join(ids)}")


def main():
    apk = sys.argv[1]
    # Both earlier versions are part of the check; without one of them it proves nothing.
    for earlier in ("old.apk", "previous.apk"):
        if not os.path.exists(earlier):
            sys.exit(f"{earlier} is missing: there is nothing to install over")
    token = ha_token()
    names = {}
    for entity in ha("/api/states", token=token):
        if entity["entity_id"].split(".")[0] in SWITCHABLE and "friendly_name" in entity["attributes"]:
            names.setdefault(entity["attributes"]["friendly_name"], []).append(entity["entity_id"])

    # Room for the app's own lines next to everything else the system logs.
    run("logcat", "-G", "16M")
    run("uninstall", PACKAGE)
    adb("install", "old.apk")
    start("the old app")
    adb("install", "-r", apk)
    start(f"{apk} over the old app")
    sign_in()
    switch_it(names, token)

    run("uninstall", PACKAGE)
    adb("install", "previous.apk")
    start("the previous own version")
    sign_in()
    example_switch(names)
    adb("install", "-r", apk)
    start(f"{apk} over the previous own version")
    switch_it(names, token)


main()
