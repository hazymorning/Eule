#!/usr/bin/env bash
# Installs the signed APK over the old app and over the previous own version, starting the app each time.
set -euo pipefail

package="$PACKAGE"
apk="$APK"

start() {
  adb logcat -b all -c
  adb shell monkey -p "$package" -c android.intent.category.LAUNCHER 1 > /dev/null
  sleep 10
  if adb logcat -d -b crash | grep -q "$package"; then
    adb logcat -d -b crash
    echo "$1: the app crashed" >&2
    exit 1
  fi
  if ! adb shell pidof "$package" > /dev/null; then
    adb logcat -d | tail -200
    echo "$1: the app is not running" >&2
    exit 1
  fi
  echo "$1: running"
}

over() {
  adb uninstall "$package" > /dev/null 2>&1 || true
  adb install "$2"
  start "$1"
  adb install -r "$apk"
  start "$apk over $1"
}

over "the old app" old.apk
if [ -f previous.apk ]; then
  over "the previous own version" previous.apk
fi
