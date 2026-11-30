#!/usr/bin/env bash
# Runs the release workflow's scripts through several situations. Usage: scenarios.sh <release.yml> <version>...
set -u
sim="$(cd "$(dirname "$0")" && pwd)"
workflow="$1"; shift
state=/tmp/zuhause/release-fix/state
rm -rf "$state"; mkdir -p "$state"
cert() { grep -h 'Signing certificate SHA-256' "$1" | head -n 1 | sed 's/.*: //'; }
n=0
for version in "$@"; do
  n=$((n + 1))
  : > "$state/calls.log"
  echo "=== Run $n: versionName $version (draft: $([[ -d $state/vault ]] && echo exists || echo none); published: $(ls "$state" | sed -n 's/^published-//p' | tr '\n' ' '))"
  python3 -I "$sim/run-release.py" "$workflow" "$version" "$state" "/tmp/zuhause/release-fix/temp" | tee "$state/run-$n.log"
  echo "    gh calls:"; sed 's/^/      /' "$state/calls.log"
  cp /tmp/zuhause/release-fix/temp/Zuhause-"$version".apk "$state/signed-$n.apk"
done
echo "=== Signed APK of the last run"
apksigner=/opt/android-sdk/build-tools/37.0.0/apksigner
"$apksigner" verify --verbose --min-sdk-version 29 "$state/signed-$n.apk" 2>&1 | grep -E '^(Verifie|Number)' | sed 's/^/    /'
/opt/android-sdk/build-tools/37.0.0/zipalign -c -P 16 4 "$state/signed-$n.apk" && echo "    zipalign -c -P 16 4: aligned"
ls "$state"/signed-*.apk | sed 's/^/    /'
ls /tmp/zuhause/release-fix/temp/*.idsig 2>/dev/null || echo "    no .idsig file"
echo "=== Certificates per run"
for f in "$state"/run-*.log; do echo "    $(basename "$f"): $(cert "$f")"; done
echo "=== Keystore draft published by accident"
echo false > "$state/vault-draft"; : > "$state/calls.log"
python3 -I "$sim/run-release.py" "$workflow" 0.1.1 "$state" /tmp/zuhause/release-fix/temp | grep -E 'error|exit 1|result'
echo "    gh calls:"; sed 's/^/      /' "$state/calls.log"
