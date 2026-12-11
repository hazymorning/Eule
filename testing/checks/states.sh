#!/bin/bash
# One-off: the dashboard's error state for an unreadable library, and the notice when changes cannot be saved.
A=adb
PKG=io.github.hazymorning.zuhause
DIR=files/balm2
dump() { $A shell "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1; $A exec-out cat /sdcard/ui.xml 2>/dev/null; }
texts() { dump | python3 -c "
import sys, xml.etree.ElementTree as ET
try:
    root = ET.fromstring(sys.stdin.read())
except ET.ParseError:
    sys.exit()
for n in root.iter('node'):
    if n.get('text'): print(n.get('text'))
"; }
has_res() { dump | grep -q "resource-id=\"$1\""; }
wait_res() { for i in $(seq 1 200); do has_res "$1" && return 0; sleep 3; done; echo "missing $1" >&2; return 1; }
wait_text() { for i in $(seq 1 200); do texts | grep -qF "$1" && return 0; sleep 3; done; echo "missing text: $1" >&2; return 1; }
gone_text() { for i in $(seq 1 200); do texts | grep -qF "$1" || return 0; sleep 3; done; echo "still there: $1" >&2; return 1; }
start() { $A shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $PKG/io.github.hazymorning.balm.MainActivity >/dev/null; }
tap_res() {
  for i in $(seq 1 200); do
    b=$(dump | python3 -c "
import sys, re, xml.etree.ElementTree as ET
try:
    root = ET.fromstring(sys.stdin.read())
except ET.ParseError:
    sys.exit()
for n in root.iter('node'):
    if n.get('resource-id') == '$1':
        l, t, r, b = map(int, re.findall(r'\d+', n.get('bounds')))
        print((l + r) // 2, (t + b) // 2)
        break
")
    [ -n "$b" ] && { $A shell input tap $b; return 0; }
    sleep 3
  done
  echo "missing $1" >&2; return 1
}

$A shell am force-stop $PKG
$A shell run-as $PKG sh -c "'cp $DIR/library.json $DIR/keep.json && echo {broken > $DIR/library.json'"
start
wait_res dashboard-error && echo "unreadable library: error state shown"
texts | head -20
$A shell run-as $PKG ls $DIR
$A shell am force-stop $PKG
$A shell run-as $PKG sh -c "'mv $DIR/keep.json $DIR/library.json && rm -f $DIR/library-unreadable-*.json'"
start
wait_res open-settings && echo "library back"
tap_res open-settings
tap_res open-module
wait_res block-enabled
$A shell run-as $PKG chmod 500 $DIR
tap_res block-enabled
wait_text "Changes can’t be saved right now" && echo "save failure notice shown"
$A shell run-as $PKG chmod 700 $DIR
tap_res block-enabled
gone_text "Changes can’t be saved right now" && echo "notice gone after a successful save"
$A shell input keyevent KEYCODE_BACK
$A shell input keyevent KEYCODE_BACK
