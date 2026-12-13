"""Installs the signed release over the previous release, or fresh before the first one, then signs in to the Home
Assistant from testing/home-assistant/start.sh and taps the example switch."""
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
SWITCHABLE = ("light", "switch", "input_boolean", "automation")
# A button with aria-pressed reaches the accessibility tree as a toggle button.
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
    # Without the old file, a failed dump cannot pass for the current screen.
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
    # Clearing the log fails on some emulators, so only entries after this moment count.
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
    # The keyboard covers the connect button, so this connects with the keyboard's Go key.
    wait("the connect button", tagged("connect"))
    adb("shell", "input", "keyevent", "KEYCODE_ENTER")

    # Typing before the focus has moved would land in the previous field.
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
    # A tile's label starts with the entity's name, as in "Bed Light Off"; the longest matching name is the right one.
    longest_first = sorted(names, key=len, reverse=True)

    def named(label):
        return next((name for name in longest_first if label == name or label.startswith(name + " ")), None) if label else None

    def find(root):
        for node in in_page(root):
            if node.get("class") in BUTTONS:
                name = named(node.get("content-desc")) or named(node.get("text"))
                if name:
                    return node, name
        return None

    return wait("the example switch with a name from Home Assistant", find)


def switch_it(names, token):
    # A stalled emulator can deliver a tap late enough to count as a hold, which opens the tile's details instead:
    # then back and tap again.
    for attempt in range(3):
        if attempt and any("Back" in (node.get("text"), node.get("content-desc")) for node in in_page(screen())):
            adb("shell", "input", "keyevent", "KEYCODE_BACK")
        node, name = example_switch(names)
        ids = names[name]
        before = {id: ha(f"/api/states/{id}", token=token)["state"] for id in ids}
        tap(node)
        end = time.monotonic() + 20
        while time.monotonic() < end:
            if any(ha(f"/api/states/{id}", token=token)["state"] != state for id, state in before.items()):
                print(f"the example switch switched {', '.join(ids)}")
                return
            time.sleep(1)
    fail(f"tapping the example switch did not switch {', '.join(ids)}")


def main():
    apk = sys.argv[1]
    token = ha_token()
    names = {}
    for entity in ha("/api/states", token=token):
        if entity["entity_id"].split(".")[0] in SWITCHABLE and "friendly_name" in entity["attributes"]:
            names.setdefault(entity["attributes"]["friendly_name"], []).append(entity["entity_id"])

    # A larger log buffer keeps the app's lines among everything else the system logs.
    run("logcat", "-G", "16M")
    run("uninstall", PACKAGE)
    if os.path.exists("previous.apk"):
        adb("install", "previous.apk")
        start("the previous release")
        sign_in()
        example_switch(names)
        adb("install", "-r", apk)
        start(f"{apk} over the previous release")
    else:
        adb("install", apk)
        start(apk)
        sign_in()
    switch_it(names, token)

main()
