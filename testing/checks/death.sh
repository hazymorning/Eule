#!/bin/bash
# One-off: typed input survives rotation, background and process death. Drives the app from outside the process.
A=adb
PKG=io.github.hazymorning.zuhause
dump() { $A shell uiautomator dump /sdcard/ui.xml >/dev/null 2>&1; $A shell cat /sdcard/ui.xml; }
bounds_of() { dump | python3 -c "
import sys,re
x=sys.stdin.read()
m=re.search(r'<node[^>]*resource-id=\"$1\"[^>]*bounds=\"\[(\d+),(\d+)\]\[(\d+),(\d+)\]\"',x)
print('' if not m else '%d %d'%((int(m.group(1))+int(m.group(3)))//2,(int(m.group(2))+int(m.group(4)))//2))"; }
text_of() { dump | python3 -c "
import sys,re,html
x=sys.stdin.read()
m=re.search(r'<node[^>]*text=\"([^\"]*)\"[^>]*resource-id=\"$1\"',x)
print('' if not m else html.unescape(m.group(1)))"; }
wait_res() { for i in $(seq 1 60); do b=$(bounds_of "$1"); [ -n "$b" ] && { echo "$b"; return 0; }; sleep 3; done; echo "missing $1" >&2; return 1; }
tap_res() { b=$(wait_res "$1") || exit 1; $A shell input tap $b; }

$A shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -n $PKG/io.github.hazymorning.balm.MainActivity >/dev/null
tap_res open-settings
tap_res open-module
tap_res new-block
tap_res block-name
$A shell input keycombination 113 29
$A shell input keyevent KEYCODE_DEL
$A shell input text "Kept%sname"
sleep 3
echo "typed: '$(text_of block-name)'"
$A shell settings put system accelerometer_rotation 0
$A shell settings put system user_rotation 1
sleep 10
echo "after rotation: '$(text_of block-name)'"
$A shell settings put system user_rotation 0
sleep 10
echo "after rotating back: '$(text_of block-name)'"
$A shell input keyevent KEYCODE_HOME
sleep 5
echo "pid before kill: $($A shell pidof $PKG)"
$A shell am kill $PKG
sleep 3
echo "pid after kill: '$($A shell pidof $PKG)'"
$A shell am start -W -a android.intent.action.MAIN -c android.intent.category.LAUNCHER -f 0x10200000 -n $PKG/io.github.hazymorning.balm.MainActivity | grep -i "status\|launchstate"
wait_res block-name >/dev/null && echo "after process death: '$(text_of block-name)' (pid $($A shell pidof $PKG))"
$A shell input keyevent KEYCODE_BACK
