# Update mechanism: comparison of the three options

Decision: **Update mechanism**. Written 2026-12-01 by the comparing engineer. Inputs: `option-1.md` (GitHub
REST release JSON as manifest, file download, install on `onStop`), `option-2.md` (one manifest asset,
streamed into a session, one tap per update), `option-3.md` (one manifest asset, file download, silent
install at a "quiet exit"), their evidence under `evidence/update-mechanism/option-1/`,
`evidence/update-mechanism/option-2/` and `evidence/update-mechanism-3/`, and the re-checks in section 3.
Sources fetched for the re-checks are kept under `/tmp/zuhause/update-comparison/` (not committed).

**Favourite: option 3, trimmed, with three parts taken from options 1 and 2 and one correction found here.**
That means one `update.json` asset per release, read from `releases/latest/download/`, with `versionCode`
deciding. The APK is downloaded to a file and verified before any session exists. Installation is silent at
the moment the user leaves the app of their own accord. The reasons are in section 5 and the exact shape in
section 6. A fresh agent must still argue against this before it is recorded (section 8).

## 1. Criteria and weights

The weights come from the brief's §3.8 sentence (which names the outcome), the principles (usable at once,
reduced, child-proof), the quality bar (no dead control, nothing lost on process death, calm copy), the
engineering standard (small surface, one pattern per concern, no suppression without reason), and risk
and cost. Each option scores 1 (poor) to 5 (best) on each criterion.

| # | Criterion | Weight | What counts |
|---|---|---|---|
| C1 | Fewest confirmations | 20 | "installs with as few confirmations as Android allows". Taps and system dialogs per update, by Android version, after the one-time "Install unknown apps" grant |
| C2 | Other brief rules | 15 | "the repository's releases if public, else a configurable address"; "talks only to the user's Home Assistant and the update address"; "Settings: connection, sign out, version, update. Nothing else."; "says so calmly"; the release stays "one signed release APK" |
| C3 | What the household experiences | 15 | The app never closes under a finger or in the middle of a flow (photo picker, sign-in). Nothing is lost. One calm line, no nagging |
| C4 | Verification and security | 15 | Integrity (size, SHA-256), authenticity (package, version, signer), what an attacker on the path or with the GitHub account can do, and how failures are worded |
| C5 | Robust to change and failure | 10 | Rate limits, API versions, platform changes (target-SDK floor, update ownership, developer verification), process death mid-download |
| C6 | Cost and simplicity | 15 | Lines of code, moving parts, release-workflow change, persistence, suppressions, speculative fields |
| C7 | Verifiable end to end | 10 | Acceptance 10 ("a higher version in a local manifest is noticed, downloaded, and installation begins") as an emulator scenario, with a truly higher APK and the path a real phone takes |

## 2. Are the options really different?

A self-update has three axes. The options fill them as follows:

| Axis | Option 1 | Option 2 | Option 3 |
|---|---|---|---|
| Manifest and version authority | GitHub REST `releases/latest` JSON; `tag_name` against the installed `versionName`; GitHub's computed `digest` | Own `update_manifest.json` asset; `versionCode` | Own `update.json` asset written from the signed APK; `versionCode`, `size`, `minSdk` |
| Download | File in `cacheDir`, Range resume | Streamed into the session, hashed on the way, no file | File in `noBackupFilesDir`, Range resume |
| Install moment | Silent in `onStop` (guard: not a rotation) | On a tap in Settings, every update | Silent at a "quiet exit" (guard: not a rotation, no own activity started, no unsaved text) |

Options 1 and 3 share the install API and almost the same install moment. They differ in manifest, version
authority and the exit guard, and that guard turns out to matter (section 4). Option 2 differs on all three
axes. The install **API** is the same in all three, and it cannot differ. The only other public route is
`ACTION_INSTALL_PACKAGE`/`ACTION_VIEW`, which always shows the installer and is "deprecated in API level 29.
use PackageInstaller instead" (Intent reference, fetched 2026-12-01). Silent installs otherwise need
`INSTALL_PACKAGES`, device-owner status or root (AOSP `computeUserActionRequirement`, below). An external
updater app (a store client) would put a second app between the household and Zuhause, against "Reduced"
and "No third-party SDKs". So the three cover the real design space and no fourth option was developed.

## 3. Claims that decide the outcome, re-checked

| Claim | Who relies on it | Check | Result |
|---|---|---|---|
| A self-update installs with no confirmation from API 31 once "Install unknown apps" is granted | all (1, 3 for zero taps) | SessionParams reference, `setRequireUserAction`: conditions are `USER_ACTION_NOT_REQUIRED`, target "API 35 or higher on Android C (API 37)", installer "Updating itself", and "declares the UPDATE_PACKAGES_WITHOUT_USER_ACTION permission". "Session owners should always be prepared to handle STATUS_PENDING_USER_ACTION" | **Confirmed.** Target 37 clears every listed floor |
| Both permissions are needed, and the grant cannot be skipped | all | AOSP `main` `PackageInstallerSession.java` lines 1157–1167: `isInstallDisabledForPackage(...)` → `USER_ACTION_REQUIRED` first, then the silent branch needs `USER_ACTION_NOT_REQUIRED && isUpdateWithoutUserActionPermissionGranted && (... \|\| isSelfUpdate)`; `isSelfUpdate = targetPackageUid == mInstallerUid` (line 1105) | **Confirmed.** Who installed the first copy does not matter, unless an update owner exists (line 1150 → `USER_ACTION_REQUIRED_UPDATE_OWNER_REMINDER`) |
| A commit from `onStop`, with the app no longer visible, still installs silently | 1, 3 | Searched `PackageInstallerSession.java` and `PackageInstallerService.java` (`main`) for foreground, importance and background checks: none. After parsing, lines 2760–2776 check only the target SDK (`SILENT_INSTALL_ALLOWED` compat change) and the 30 s `SilentUpdatePolicy` | **Confirmed by source.** Only `STATUS_PENDING_USER_ACTION` needs the foreground (to start `EXTRA_INTENT`); all three handle that |
| 30 s throttle between two silent updates | 1, 3 | `SilentUpdatePolicy.java` line 38, `SILENT_UPDATE_THROTTLE_TIME_MS = 30 s` | **Confirmed.** It matters only for the scenario order |
| An uncommitted session can wait indefinitely for the quiet exit | 3 (R11: "the copy into the session happened earlier, at Ready") | `PackageInstallerService.java` line 171 `MAX_AGE_MILLIS = 3 days`; `expireSessionsLocked` (lines 556–578) abandons a non-staged session older than that | **Refuted as stated.** A session staged at Ready dies after 3 days. The verified file must stay the source, and the session is re-staged when `mySessions` no longer holds it (section 6) |
| GitHub computes a `sha256` digest for every asset | 1 | `gh api repos/hazymorning/Eule/releases`: both assets of the draft `release-keystore` carry `digest: "sha256:…"`. `immutable: false` | **Confirmed** on this repository |
| `releases/latest` skips drafts and pre-releases, and there is no release yet | all | `gh api repos/hazymorning/Eule/releases/latest` → 404; `curl -I github.com/hazymorning/Eule/releases/latest/download/update.json` → 404 | **Confirmed.** "No release yet" must read as "up to date", silently. All three do this |
| The signing job can derive the manifest from the signed APK | 3 | `release.yml` on `dev`, line 127: `apksigner="$ANDROID_HOME/build-tools/37.0.0/apksigner"`. `aapt2` ships in the same build-tools directory | **Confirmed.** No checkout or Gradle is needed in that job |
| A context-registered `RECEIVER_NOT_EXPORTED` receiver gets the commit status | 2, 3 | Not re-checked; option 3 lists it as its own risk R10 | **Avoided** in the favourite: a manifest receiver with `exported="false"`, as option 1 and Signal's website build do. It also wakes the new or the cached process when the status arrives after the app left |
| GitHub REST allows 60 unauthenticated requests per hour per IP | 1 | Cited by options 1 and 3 (rate-limits page). Not re-fetched, because it does not decide the outcome | It costs option 1 a point on C5 only: a shared carrier IP can delay a check |

The rest was measured by the proposers and their logs agree with each other. The manifest-check and
verification prototypes are option 1's `scenarios.log` S1–S8, option 2's `check.log` and option 3's
`scenarios.log` (13 cases, including Range resume and a foreign signer). No proposer could run
`PackageInstaller`, because no emulator exists in the sandbox. That is why section 7 puts the session in the
emulator scenario. No further prototype was needed here: the points in dispute were settled by source.

## 4. Scores

| Criterion (weight) | Option 1 | Option 2 | Option 3 |
|---|---|---|---|
| C1 Fewest confirmations (20) | **5**. 0 on API 31–37 after the grant; the system dialog on 29–30, the platform floor | **2**. One in-app "Update" tap on every update, although Android allows 0 on API 31+. The proposer chose the tap to avoid closing the app under the finger (its §3), which option 3 solves without the tap | **5**. Same as option 1 |
| C2 Other brief rules (15) | **3**. Three hosts (`api.github.com`, `github.com`, `release-assets.githubusercontent.com`). A "configurable address" must imitate GitHub's REST JSON, and the "local manifest" is a fake GitHub API. Zero release change and no extra asset | **4**. Two hosts. A static file works at any address. One small asset next to the one APK. Settings: one row, no check button | **4**. Same hosts and asset as 2. Its "Check" action on every row is one control more than needed (trimmed in section 6) |
| C3 Household experience (15) | **3**. Its only guard is `!isChangingConfigurations`. Opening the photo picker (edit mode, backdrops) stops `MainActivity` and commits, so the picked image is lost to a killed process. No "Updated to" line | **3**. After the tap the app closes under the finger, said in advance by copy. The user must open Settings to learn that an update exists | **5**. Installs only when the user left of their own accord, never while the app started the picker, the permission page or a browser, or while text is unsaved. "Updated to 0.3.0" once |
| C4 Verification and security (15) | **5**. Size and GitHub's digest, then package, `versionCode` > installed and signer from the archive, then the platform | **4**. SHA-256 before commit, then the platform. There is no archive check: a manifest that claims N+1 over an APK of N reinstalls N and offers "N+1" forever. No size cap on the stream | **5**. Size, SHA-256, package, `versionCode` equal to the manifest, single signer via `hasSigningCertificate`, then the platform. Body caps for the manifest and the APK |
| C5 Robust to change and failure (10) | **3**. REST rate limit per IP; tied to an API version header and the asset `digest` field; the version comes from parsing tag strings | **4**. No rate limit or API version. No resume, so process death mid-download starts over | **4**. Like 2, with Range resume and persisted state. The quiet-exit guard depends on every activity launch going through `MainActivity` (its R8) |
| C6 Cost and simplicity (15) | **3**. About 400 lines, zero workflow lines, ~80 lines of tests | **5**. About 140 lines, ~10 workflow lines, no store, no file, nothing in the manifest but two permissions | **2**. About 430 lines plus a store, a `minSdk` field no one needs (minSdk is fixed at 29 by the brief), and an override of a method `ComponentActivity` marks deprecated, so a suppression is needed |
| C7 Verifiable end to end (10) | **4**. Two builds with a truly higher APK, served by a ~100-line fake GitHub server. Proves the silent path after a tap | **3**. The same APK served under a higher claimed version and reinstalled. Proves "installation begins", not a version change | **5**. A truly higher APK, a static `update.json`, the zero-tap path (press Home, then `dumpsys` shows N+1), the path without the grant, and a wrong-checksum negative |
| **Weighted (of 500)** | **380** | **350** | **430** |

Arithmetic: option 1 = 100+45+45+75+30+45+40; option 2 = 40+60+45+60+40+75+30; option 3 = 100+60+75+75+40+30+50.

## 5. Why option 3

1. **It is the only option that meets §3.8 literally without paying for it in the household's experience.**
   Android 12 and later allow zero confirmations for a self-update (section 3). Option 2 adds a tap per
   update that Android does not require. Option 1 removes the tap but chooses its moment badly: `onStop`
   also fires when Zuhause itself opens the photo picker or the "Install unknown apps" page. The install
   then kills the process under that flow. Option 3's quiet-exit rule is the difference between "silent"
   and "silent and harmless".
2. **A static manifest beats the REST API on the brief's own terms.** "Else a configurable address" is then
   any static file host, and the local manifest of acceptance 10 is the same file served by
   `python3 -m http.server`. There is one host fewer, no rate limit and no API version. `versionCode` is an
   integer, so no tag strings are parsed. Option 1's strongest point, needing no release change, costs
   only ~15 lines in a job that already holds build-tools. GitHub's `digest` adds no trust over a hash
   written by the same workflow on the same release: option 1's own §3.3 makes that argument against a
   checksum asset, and it applies here too. The signing key is what protects installed copies.
3. **Download to a file, not into the stream.** A silent install at a later moment needs a verified APK
   that outlives the process. A session alone does not, because the platform expires it after three days.
   Option 2's streaming is right only for its tap-now design.
4. **What option 3 costs too much, the favourite drops** (section 6). That brings it to option 1's size,
   still well above option 2's 140 lines. The extra lines are resume, the archive checks and the exit guard.
   Each answers a failure listed in section 4.

## 6. The favourite, exactly

Option 3 as written, with these changes:

| Change | From | Reason |
|---|---|---|
| Drop `minSdk` from `update.json`, `NotForThisPhone` and the minSdk archive check | trim | minSdk is fixed at 29 by the brief. Should a release ever raise it, the platform refuses with `STATUS_FAILURE_INCOMPATIBLE`, which reads as `InstallFailed`. No speculative field |
| Manifest fields: `versionCode`, `versionName`, `apk` (absolute, tag-pinned in releases, relative allowed), `size`, `sha256` | 2 and 3 | `size` drives the metered prompt, resume completeness and the body cap |
| Write `update.json` in the same `gh release create` call as the APK, values from `aapt2 dump badging` of the signed APK | 2 (same call), 3 (from the APK) | `latest` never points at a release without a manifest; one source of truth |
| No "Check" action. Opening Settings re-checks when no check runs; cold start checks after the first frame if the last check is older than 12 h | 2 | "Reduced"; a failed check is not something the user can act on |
| Status receiver declared in the manifest, `exported="false"`, explicit `PendingIntent` with `FLAG_MUTABLE` | 1 | Removes option 3's R10. It also catches a status that arrives after the app left |
| One `domain-config` for `github.com` and `release-assets.githubusercontent.com`: `cleartextTrafficPermitted="false"`, system anchors only. An https address never follows a redirect to http | 1 | Fills the slot the sign-in decision reserved for the update host (`decisions/sign-in-and-connection.md`, network security config, line 564) |
| The verified file in `noBackupFilesDir/update/` stays the source. The session is staged from it at `Ready`, and re-staged at start when `packageInstaller.mySessions` no longer holds it. A newer manifest abandons the old session and deletes the old file | new (section 3) | The platform expires uncommitted sessions after 3 days |
| Errors worded in Settings: `Offline`, `ChecksumMismatch` (also covers a broken download), `NotSignedByUs`, `InstallFailed`, `VerificationBlocked` | trim of 3 | One wording per thing the user can tell apart |

Unchanged from option 3:
- the auto-download on unmetered networks, with "Download" and the size on metered ones;
- Range resume;
- the archive checks (package, `versionCode` equal to the manifest, single signer via `hasSigningCertificate`);
- the quiet-exit rule;
- "Update now" in Settings (which closes the app, said in advance);
- the Settings rows;
- `UpdateStore` through the architecture decision's `Store<T>`;
- the `Update` class with `check()`, `download()`, `install()`, `leave()` (architecture decision §5.3.6);
- API 29–30 ending in the system dialog started from Settings.

Estimated cost: about 380 lines in `:app/update` plus the Settings rows, 2 permissions, 1 receiver,
1 `domain-config`, 1 meta-data, ~15 lines in `release.yml`, ~130 lines of scenario and workflow. No new
dependency.

Confirmations per update, after the one-time grant:

| Android | First update | Every later update |
|---|---|---|
| 12–17 (API 31–37) | "Allow" in Settings, the system's toggle, back. Then nothing | **nothing** |
| 10–11 (API 29–30) | "Allow", the toggle, back, the system's install dialog | "Install" in Settings, the system's install dialog |

## 7. End-to-end verification with a local manifest (acceptance 10)

Option 3's section 5, with the trimmed manifest:
1. Build `current.apk` and `newer.apk` (`versionCode` + 1), both with
   `-Pzuhause.updateAddress=http://10.0.2.2:8765/update.json`, and sign both with the run key.
2. Write `update.json` for `newer.apk` with the same release step and serve the directory with
   `python3 -m http.server 8765`.
3. Run `UpdateScenario.allowed`: grant the appop, open Settings, wait for "installs when you leave the app",
   press Home, poll `dumpsys package` until `versionCode` is N+1, restart and see "Updated to".
4. Run `UpdateScenario.notAllowed`: the system's "Install unknown apps" page is in front. That is
   "installation begins" for a phone without the grant.
5. Run one negative with a wrong `sha256`: "damaged" is shown and `dumpsys` shows no change.

Run `allowed` once per run because of the 30 s throttle. APIs 29–30, the real install dialog and the feel of
a silent swap go into the handover under "check on a real phone".

## 8. Open points for the challenger

1. **The quiet-exit guard.** Option 3 overrides `startActivityForResult(Intent, Int, Bundle?)` to see every
   own launch (`Activity.startActivity` and `ActivityResultLauncher` end there). `ComponentActivity` marks
   it deprecated, so a suppression with a reason is needed. Is there a cleaner signal that tells "the user
   left" from "we started an activity"? `onUserLeaveHint` is no such signal: it also fires for the app's
   own launches unless `FLAG_ACTIVITY_NO_USER_ACTION` is set.
2. **Silent install versus control.** The household never accepts the specific update. The brief asks for
   the fewest confirmations. Option 2's view (one tap, always visible) is the strongest counter-position.
3. **Return after a silent swap.** The process is replaced while the user is away. Whether the task's saved
   state (the open room) survives a package replace is not documented here. If not, the user returns to Home
   via a cold start, which the quality bar allows ("cold start: last state at once") but the user may notice.
4. **Option 1's manifest without a release change.** Is a REST JSON with GitHub's own digest worth keeping
   as the default, with a static `update.json` only for the configurable address? This comparison says no:
   two formats, three hosts and a rate limit.
5. **Developer verification** (global 2027) affects every option equally. The owner must register the
   package. That goes into the handover, not into this choice.
