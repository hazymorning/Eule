# Settings and the update's screens (draft 1)

dev ff97396. Settings (screens 6), the update rows (update decision S7, all six `UpdateError`s including NoSpace),
the update notice on Home (S8) and `LeaveEffect` (S6): `download()`, `install()`, `leave()` and `acknowledge()` now have callers.

Renders (looked at: tidy and grown, light and dark, small and large phone):

    flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=settings,homeUpdate \
      -Prender.instance=tidy,grown -Prender.theme=light,dark -Prender.fontScale=1.0 -Prender.phone=small,large \
      -Prender.dir=/tmp/zuhause/settings/renders

States: settings upToDate, available, downloading, silent, allow, noSpace (over a local http address, so the
cleartext line shows); homeUpdate notice.

Choices:
- `UpdatePhase.Downloading` carries the manifest's size, so the progress line reads "4.2 MB of 9.4 MB" (screens 9.2).
- Lint's DuplicateStrings: the Address row, the cleartext line and "No network" reuse `connect_address`,
  `connect_cleartext` and `connect_no_network` instead of `settings_address`, `settings_cleartext`, `connection_offline`.
- `LeaveEffect` lives in its own file (detekt TooManyFunctions in AppNavigation.kt), not private in AppNavigation as S6 says.
- The Connection row shows "Not reachable" also while HomeOnly (no copy for that case in the row).

Not checked: the sign-out sheet (a modal window the harness does not capture), the Allow page and installs on a device.
