#!/bin/bash
# One-off: an edit that was not saved survives process death, applies nothing, and can be thrown away.
A=adb
PKG=io.github.hazymorning.zuhause
dump() { $A shell "rm -f /sdcard/ui.xml; uiautomator dump /sdcard/ui.xml" >/dev/null 2>&1; $A exec-out cat /sdcard/ui.xml 2>/dev/null; }
node() { dump | python3 -c "
import sys, xml.etree.ElementTree as ET
try:
    root = ET.fromstring(sys.stdin.read())
except ET.ParseError:
    sys.exit()
for n in root.iter('node'):
    if n.get('resource-id') == '$1' or ('$2' and n.get('text') == '$2'):
        print(n.get('bounds'), '|', repr(n.get('text')), '|', n.get('enabled'))
        break
"; }
center() { python3 -c "
import re, sys
b = list(map(int, re.findall(r'\d+', sys.argv[1])))
print((b[0] + b[2]) // 2, (b[1] + b[3]) // 2)" "$1"; }
wait_node() { for i in $(seq 1 60); do n=$(node "$1" "$2"); [ -n "$n" ] && { echo "$n"; return 0; }; sleep 2; done; echo "missing $1 $2" >&2; return 1; }
tap() { n=$(wait_node "$1" "$2") || exit 1; $A shell input tap $(center "${n%% |*}"); sleep 1; }
start() { $A shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n $PKG/io.github.hazymorning.balm.MainActivity >/dev/null; }

start
sleep 5
# The settings sit behind the dashboard: pull it down at the page's top, then tap the band.
for i in 1 2 3; do
  $A shell input swipe 540 700 540 1700 250
  sleep 1
  $A shell input tap 540 230
  sleep 2
  [ -n "$(node open-module)" ] && break
done
tap open-module
tap new-block
tap block-name
$A shell input text "Kept%sdraft"
tap confirm-name
tap code
$A shell input text "Draft%stext"
sleep 2
echo "typed: '$(node code | cut -d'|' -f2)', save: $(node save | cut -d'|' -f2-)"
$A shell input keyevent KEYCODE_HOME
sleep 4
$A shell am kill $PKG
sleep 2
echo "pid after kill: '$($A shell pidof $PKG)'"
start
wait_node code >/dev/null
echo "after process death: '$(node code | cut -d'|' -f2)', save: $(node save | cut -d'|' -f2-)"
echo "draft on disk: $($A shell run-as $PKG cat no_backup/balm2/drafts.json | grep -c 'Draft text'), in the library: $($A shell run-as $PKG cat files/balm2/library.json | grep -c 'Draft text')"
$A shell input keyevent KEYCODE_BACK
wait_node discard >/dev/null && echo "leaving asks first"
tap discard
sleep 3
echo "after discarding, draft on disk: $($A shell run-as $PKG cat no_backup/balm2/drafts.json | grep -c 'Draft text'), in the library: $($A shell run-as $PKG cat files/balm2/library.json | grep -c 'Draft text'), the module is still there: $($A shell run-as $PKG cat files/balm2/library.json | grep -c 'Kept draft')"
