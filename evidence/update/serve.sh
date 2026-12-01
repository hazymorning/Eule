#!/usr/bin/env bash
# Prepares the served directory for the update live check and serves it on 127.0.0.1:8765, as S11.1 and S11.3 do on
# the emulator run: update.json is written with the jq expression of S10 (apk relative, as S11.1 says); every other
# manifest is a variant of it for one failure.
set -euo pipefail
here=/tmp/zuhause/update
served="$here/served"
rm -rf "$served"; mkdir -p "$served"
cp "$here/apks/next.apk" "$served/Zuhause-next.apk"
cp "$here/apks/next-other-signer.apk" "$served/Zuhause-other-signer.apk"
cp "$here/apks/foreign-package.apk" "$served/Zuhause-foreign.apk"
APK="$served/Zuhause-next.apk"
aapt2="/opt/android-sdk/build-tools/37.0.0/aapt2"
badging="$("$aapt2" dump badging "$APK")"
code="$(sed -n "s/^package: .* versionCode='\([0-9]*\)'.*/\1/p" <<<"$badging")"
name="$(sed -n "s/^package: .* versionName='\([^']*\)'.*/\1/p" <<<"$badging")"
jq -n \
  --argjson versionCode "$code" \
  --arg versionName "$name" \
  --arg apk "$(basename "$APK")" \
  --argjson size "$(stat -c %s "$APK")" \
  --arg sha256 "$(sha256sum "$APK" | cut -d ' ' -f 1)" \
  '{versionCode: $versionCode, versionName: $versionName, apk: $apk, size: $size, sha256: $sha256}' \
  > "$served/update.json"
m="$served/update.json"
variant() { jq "$2" "$m" > "$served/$1.json"; }
variant wrong-hash '.sha256 = ("0" * 64)'
variant size-too-small '.size = .size - 1'
variant size-too-large '.size = .size + 1'
variant wrong-package '.apk = "Zuhause-foreign.apk" | .size = '"$(stat -c %s "$served/Zuhause-foreign.apk")"' | .sha256 = "'"$(sha256sum "$served/Zuhause-foreign.apk" | cut -d ' ' -f 1)"'"'
variant wrong-signer '.apk = "Zuhause-other-signer.apk" | .size = '"$(stat -c %s "$served/Zuhause-other-signer.apk")"' | .sha256 = "'"$(sha256sum "$served/Zuhause-other-signer.apk" | cut -d ' ' -f 1)"'"'
variant older '.versionCode = 1'
variant archive-says-other-version '.versionCode = 3'
variant absolute-apk '.apk = "http://127.0.0.1:8765/Zuhause-next.apk"'
variant apk-other-scheme '.apk = "https://127.0.0.1:8765/Zuhause-next.apk"'
echo '{"versionCode": 2' > "$served/malformed.json"
head -c 20000 /dev/zero | tr '\0' ' ' > "$served/oversized.json"
cat "$m"; echo; ls "$served"
