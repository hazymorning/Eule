# Update mechanism: the case against the favourite

Decision: **Update mechanism**. Written 2026-12-01 by a fresh engineer who wrote none of the options. The target
is the favourite in `comparison.md` §5–§7: option 3, trimmed. It reads `update.json` from
`releases/latest/download/`, downloads the APK to a file, verifies it, and installs silently "at the moment
the user leaves the app of their own accord". Sources fetched for this challenge (AOSP `frameworks/base`,
branch `main`, read 2026-12-01) are kept under `/tmp/zuhause/update-challenge/src/` with `SHA256SUMS`. They
are not committed (third-party). Line numbers below refer to those copies.

## Verdict in short

The core holds. I tried to replace it and could not:
- One static `update.json` per release, with `versionCode` deciding, stays. Option 1's REST JSON loses on hosts,
  rate limit and format (A6).
- The verified file as the source, with archive and signer checks before any session, stays.
- Zero confirmations on API 31+ after the one-time grant stays. The brief asks for "as few confirmations as
  Android allows". Option 2's tap on every update is one more than Android requires (A6).

One part of the favourite is wrong as written, and it is the part that earns option 3 its lead on C3:

1. **The "quiet exit" is not quiet.** The rule is `onStop` minus rotation, own launches and unsaved text. That
   also fires when the screen turns off (power button or timeout), on an incoming call, and when an alarm
   rings. For a phone that controls a home, "tap a light, lock the phone" is the most common way the app
   stops. A package replace finishes the app's activities (A2). So the household unlocks the phone and
   Zuhause is gone, though they never left it. That is the "app closes under the finger" that §5.1 says
   option 3 avoids. The platform has a documented signal for "left by the user's choice":
   `onUserLeaveHint`. Use it as the trigger (A1).

Three smaller points must change or be written down before the decision is recorded:

2. Open point 3 is settled, against the hope in §8. A silent swap destroys the task with its saved state
   (A2). That is acceptable only when the user really went Home. It is a further reason for A1, and edit mode
   needs a guard.
3. The first update on every phone, and every update on API 29–30, waits silently in Settings (A3). The
   household is never told. "Says so calmly" needs at least a line in the handover. A one-time note is
   better.
4. Hidden cost that answers no failure in the brief: `UpdateStore` and Range resume (A4). Checking only at
   cold start misses phones whose process lives for days (A4).

Re-scored (A6), the favourite as written drops to 400 of 500. That is still above option 1 (380) and
option 2 (350). With the changes below it rises to 445 (460 with the A3 note) and is about 60 lines smaller.

## A1. The install moment fires on screen-off, calls and alarms

**Claim under attack** (comparison §5.1, option 3 §3.5): the app "installs only when the user left of their
own accord". The trigger is `MainActivity.onStop()` when `!isChangingConfigurations`, no own activity was
started since `onStart`, and no unsaved text exists.

**What the platform does on screen-off.** `TaskFragment.sleepIfPossible` (wm/TaskFragment.java lines
1022–1055) first pauses the resumed activity (`startPausing(true /* uiSleeping */, …, "sleep")`). It then
refuses to let the display sleep while the task fragment "still need[s] to tell some activities to stop"
(lines 1040–1047). So locking the phone, or letting the screen time out, runs `onPause` then `onStop` on
`MainActivity`. None of the favourite's three guards excludes this:
- it is not a configuration change;
- no own activity was started;
- a household that has just toggled a light has no unsaved text.

The same holds for any activity another component brings to the front without the user's choice, such as
the in-call screen or an alarm.

**Consequence.** The commit runs and the package is replaced while the phone is locked. A replace finishes
the app's activities (A2), so on unlock the launcher or the previous app is in front. A user who locked the
phone mid-use returns to find the app closed. It happens on the first lock after each download, which for
this app is almost always within minutes of a check.

**The documented signal.** `Activity.onUserLeaveHint()` (core/java/android/app/Activity.java lines
2676–2692; also https://developer.android.com/reference/android/app/Activity#onUserLeaveHint()): "Called as
part of the activity lifecycle when an activity is about to go into the background as the result of user
choice. For example, when the user presses the Home key, onUserLeaveHint will be called, but when an
incoming phone call causes the in-call Activity to be automatically brought to the foreground,
onUserLeaveHint will not be called on the activity being interrupted." It is called right before `onPause`.
Checked in the source:

| Way out | `onUserLeaveHint` | Source |
|---|---|---|
| Screen off, timeout | no | `startPausing(uiSleeping, …)` takes `mTaskSupervisor.mUserLeaving` (TaskFragment.java 1713–1714). That flag is set only by an activity start (ActivityStarter.java 2719: `mUserLeaving = (mLaunchFlags & FLAG_ACTIVITY_NO_USER_ACTION) == 0`), by `moveTaskToFront` without `MOVE_TASK_NO_USER_ACTION` (ActivityTaskSupervisor.java 1548), or by a committed transient launch. Sleep does none of these |
| Home button, gesture Home, switch in Recents | yes | A committed transient launch pauses "with user-leaving" (Transition.java 1248–1252, comment: "If not going auto-pip, the activity should be paused with user-leaving"). Auto-PiP on Home depends on the same flag (TaskFragment.java 1802–1803) |
| Incoming call | no | documented example above |
| Own launch (photo picker, "Install unknown apps" page) | **yes**, unless the intent carries `FLAG_ACTIVITY_NO_USER_ACTION` | ActivityStarter.java 2719. The comparison's §8.1 is right about this |
| `finish()` / back out | no | ActivityRecord.java 3748–3751: "finish() => pause with userLeaving=false" |

**Fix.** Set a flag in `onUserLeaveHint`. Clear it in `onResume`. In `onStop`, commit only if the flag is
set, the user did not just start an own activity, and the edit-mode and unsaved-text guards hold.
`isChangingConfigurations` then has nothing left to exclude, because rotation produces no hint. Own launches
still need excluding. The favourite's flag (the `startActivityForResult` override) can stay. Or the three
own launch sites can add `FLAG_ACTIVITY_NO_USER_ACTION`, which removes the deprecated override and its
suppression. I prefer the flag on the intents. There are only three sites, and none of them may be
anything but a user's own action inside the app. The cost is a few lines, and it is cheaper than the
override.

**What is lost.** Backing out of the root activity gives no hint, so it no longer installs. On Android 12+
that back press moves the task to the back rather than finishing it, and whether that path sets user-leaving
is not established here. The update then waits for the next Home press, which is harmless. Fewer install
moments is the right failure direction. Check it on a real phone.

## A2. A silent swap removes the task (comparison §8.3, settled)

`PackageFreezer` calls `killApplication` / `killApplicationSync` for the package being installed (PackageFreezer.java
lines 85–91). The install path creates it with `REASON_PACKAGE_UPDATED` (InstallPackageHelper.java 1306–1308,
1898–1899). `killApplication` posts `KILL_APPLICATION_MSG` (ActivityManagerService.java 3912–3935). Its
handler runs `forceStopPackageLocked(pkg, appId, false, false, true /* doit */, …)` (lines 1823–1834). That
calls `mAtmInternal.onForceStopPackage(packageName, doit, …)` (line 4337), and then
`killPackageProcessesLSP(…, false /* allowRestart */, doit, …, true /* setRemoved */, …)` (4346–4348).
`onForceStopPackage` finishes the package's activities (ActivityTaskManagerService.java 6776–6787). Those with a
live process "will be removed when handling process died with WindowProcessController#isRemoved == true".

So the back stack and the saved instance state (the open room, an open sheet) do not survive. The next launch
is a cold start. The quality bar allows this only for a process the user killed ("App killed and
cold-started: last state at once"). It does not allow it for "return from background lose nothing". With A1
the swap happens only after the user went Home on purpose, so a cold start on return is what they would get
from any long absence. Without A1 it happens behind a locked screen. Two more consequences:
- **Edit mode must be a guard.** Pressing Home in the middle of an edit and coming back must not drop the user
  out of edit mode. Unsaved text alone is too narrow a guard.
- Whether the Recents entry survives an update (empty task, relaunch from root) is not settled by this
  reading. Check it on a real phone.

## A3. "Says so calmly" when nothing can happen silently

The favourite shows update state only in the Settings "Update" row. Two cases cannot install without the
user:
- `NeedsAllow`: every phone, at its first update, because "Install unknown apps" is off until granted. Android
  never waives this (comparison §3, `isInstallDisabledForPackage`).
- `SystemDialog`: every update on API 29–30.

In both cases the app downloads, verifies, and then waits until someone happens to open Settings. The owner
does not know an update exists. He has no reason to open Settings, so the first release after the beta never
arrives. The brief's sequence is "checks …, **says so** calmly, downloads, verifies, and installs". A row
that no one opens says nothing. Acceptance 10 does not catch this, because its scenario opens Settings.

The minimum is one line in the handover ("Open Settings once and allow installing updates"). Better is one
discreet line when an update is `Ready` and needs the user, shown once. It would use the same component as
the connection notice and lead to Settings with one tap. I am not adding a new component here, only using the
notice pattern the brief already requires ("a discreet note appears"). The lead decides. If the line is
rejected, the handover line becomes mandatory.

## A4. Hidden cost and one gap

- **`UpdateStore` is not needed.** It holds the last check time, the manifest of the verified file, and the
  version being installed. Instead, name the verified file `update/<versionCode>.apk`, written as `.part` and
  renamed only after every check passes. The name is then the verified state. On start, a file whose
  `versionCode` equals the own one means "just updated": show "Updated to <own versionName>" once and delete
  it. A lower one is deleted. A higher one is `Ready`, and its `versionName` comes from
  `getPackageArchiveInfo` or the next manifest. The last check time can live in memory, since a re-check
  after process death costs one 16 KiB request. This removes a store, a file format, and a persistence
  concern from §6's "one pattern per concern" count.
- **Range resume is not worth its lines.** The APK is about 10 MB and is downloaded only on unmetered
  networks. A cut download simply restarts at the next check. Resume needs the persisted state that the
  point above removes, plus a `206`/`200` branch. Option 3's own estimate puts the favourite at about 380
  lines. These two trims take out roughly 60.
- **Check moment.** The favourite (§6) checks "on cold start after the first frame if the last check is older
  than 12 h", plus when Settings opens. A cached process can live for days, and a home app is reopened warm.
  Option 3 originally also checked at `ON_START` when the last check was older than 12 h. Keep that. It costs
  nothing.

## A5. Claims re-checked

| Claim | Verdict | Source |
|---|---|---|
| `onUserLeaveHint` "also fires for the app's own launches unless `FLAG_ACTIVITY_NO_USER_ACTION` is set" (comparison §8.1) | **Right**, but it is the right *positive* signal anyway (A1) | ActivityStarter.java 2719 |
| "the user returns to Home via a cold start, which the quality bar allows" (§8.3, as a hope) | **Cold start confirmed. "Allowed" only if the user really left** | A2 |
| "Installs only when the user left of their own accord" (§5.1) | **Wrong** for screen-off, timeout, call, alarm | A1 |
| Silent self-update needs the one-time grant, then zero taps on API 31–37 | Not disputed. The comparison's AOSP reading is consistent with the `setRequireUserAction` reference | comparison §3 |
| Uncommitted sessions expire after 3 days | Not disputed. The re-staging in §6 is needed | comparison §3 |
| The scenario module survives the app being replaced ("self-instrumenting … to be confirmed") | **Open.** `emulator-run/build.gradle.kts` sets `targetProjectPath = ":app"` and no self-instrumenting property. If its instrumentation runs in the app's process, the replace kills the test mid-scenario. Confirm on the first run. Otherwise drive step 3 of §7 from the workflow with `adb`/`dumpsys` instead of from the test | `/home/user/Eule/emulator-run/build.gradle.kts` (dev, 94e1922) |

No Gradle was run and no prototype was needed. The disputed point (which exits fire which callback) is
settled by the platform source above. An emulator cannot settle it for real phones anyway, because OEM
launchers and gesture navigation vary.

## A6. Rejected options and combinations

- **Option 2 (one tap per update).** It avoids A1 and A2 entirely, because the user starts the install and
  sees the app close. That is its real merit. But it fails the brief's literal rule on every update on
  API 31+, where Android allows zero. With A1 fixed, the favourite also never closes the app in front of the
  user. Option 2 stays behind.
- **Option 1 (REST JSON, `onStop`).** It has the same `onStop` problem in a worse form (no own-launch guard).
  It also needs three hosts, a rate limit, and a fake GitHub API for the local manifest. Nothing to take
  beyond what the comparison already took.
- **Combination worth recording.** The favourite's manifest, file and verification, with option 2's honesty
  about the moment: install silently only on a user-chosen exit (A1). In every case the platform cannot make
  silent, say so once outside Settings (A3).

Re-scoring with the comparison's weights:

| Criterion (weight) | Favourite as written | Favourite amended | Option 1 | Option 2 |
|---|---|---|---|---|
| C3 Household experience (15) | 3 (closes behind the lock screen, the common case) | 5 | 3 | 3 |
| C2 Other brief rules (15) | 4 | 4 (5 with the A3 note) | 3 | 4 |
| C6 Cost and simplicity (15) | 2 | 3 (no store, no resume, no deprecated override) | 3 | 5 |
| Others | as in comparison §4 | as in comparison §4 | as in §4 | as in §4 |
| **Weighted (of 500)** | **400** | **445** | 380 | 350 |

## What must change before recording

1. Trigger: `onUserLeaveHint` sets a flag, `onResume` clears it, and `onStop` commits only with the flag set.
   Own launches carry `FLAG_ACTIVITY_NO_USER_ACTION` (or keep the override). Add guards for edit mode and
   unsaved text.
2. State the cost of a swap in the record: the task and its saved state are gone, and the next launch is a
   cold start (A2).
3. Either a one-time discreet note when an update is ready but needs the user, or a mandatory handover
   line (A3).
4. Drop `UpdateStore` and Range resume. Let the file name carry the verified version. Check also at
   `ON_START` after 12 h (A4).
5. Confirm on the first emulator run that the scenario survives the replace, or drive §7 step 3 from the
   workflow (A5).

## Check on a real phone (for the handover)

- Lock the phone with an update `Ready`, then unlock. Zuhause must still be in front and still be the old
  version.
- Press Home with an update `Ready`, then reopen from the icon and from Recents. The new version must start,
  with "Updated to …" shown once.
- Back out of the app with an update `Ready`. Note whether it installs (A1, "what is lost").
- The first update on a phone without the grant: the note or Settings row, "Allow", then the toggle.
