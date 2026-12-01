"""What the release workflow does after signing: write update.json next to the APK."""
import hashlib, json, os, re, subprocess, sys
apk, base_url, aapt2 = sys.argv[1], sys.argv[2], sys.argv[3]
badging = subprocess.run([aapt2, "dump", "badging", apk], capture_output=True, text=True, check=True).stdout
code = int(re.search(r"versionCode='(\d+)'", badging).group(1))
name = re.search(r"versionName='([^']*)'", badging).group(1)
min_sdk = int(re.search(r"(?:minSdkVersion|sdkVersion):'(\d+)'", badging).group(1))
print(json.dumps({"versionCode": code, "versionName": name, "apk": base_url + os.path.basename(apk),
    "size": os.path.getsize(apk), "sha256": hashlib.sha256(open(apk, "rb").read()).hexdigest(), "minSdk": min_sdk}, indent=2))
