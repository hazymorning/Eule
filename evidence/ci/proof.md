# CI and tests: before, after the CI work, and final

Before = dev d1ded25; after the CI work = dev d68dab5; final = dev 19f6150 (draft 2 screens, old design kit and its
palette pipeline removed). Sandbox, 4 CPUs, Gradle timed inside the lock (wait for it excluded), other engineers'
builds running between. Lines: Kotlin in src/main against src/test* and src/testFixtures* (state.md), :emulator-run
not counted.

| | Before | After CI work | Final |
|---|---|---|---|
| Unit tests (ha-client / layout / design) | 58 (30 / 22 / 6) | 47 (28 / 13 / 6) | 42 (28 / 13 / 1) |
| Test lines ha-client / layout / design / app | 1 225 / 336 / 546 / 1 275 | 1 163 / 209 / 546 / 1 275 | 1 171 / 209 / 110 / 1 214 |
| Main lines ha-client / layout / design / app | 4 580 / 1 936 / 18 440 / 6 717 | 4 580 / 1 936 / 18 464 / 6 729 | 4 580 / 1 936 / 5 302 / 7 948 |
| Test lines / main lines, total | 3 382 / 31 949 = 10.6 % | 3 193 / 32 012 = 10.0 % | 2 704 / 19 766 = 13.7 % |
| Time inside the test JVMs ha-client / layout | 27.0 s / 2.8 s | 14.9 s / 1.7 s | 13.9 to 15.1 s / 0.8 to 1.7 s |
| `./gradlew test --rerun-tasks`, wall | 36.9, 37.0, 34.2, 34.4 s (one more run failed, log lost) | 20.7 to 27.6 s, median 25.4 s | 19.1 to 27.3 s, median 21.6 s |
| `./gradlew check --rerun-tasks`, wall | 231.0 s | 229.9 s | 148.1 s |
| `test --rerun-tasks` ten times in a row | | 10 of 10 green, 470 test runs, 0 failures | 10 of 10 green, 420 test runs, 0 failures |

The share rose because main code fell by 12 246 lines (the old kit, its catalog, its palette solver and the backdrop
pipeline that fed it) while test code fell by 489 (the palette contrast tests and the backdrop render specimens). The
render harness (app/src/testDebug/**/render/, 825 lines) and the :app live check with its stand-ins (389 lines) count
as tests, as the test budget decision says. Without the live check: 2 315 / 19 766 = 11.7 %. Under a tenth needs
about 730 lines fewer; the decision leaves that to phase 4.

check fell by a third with the old kit's compilation, lint and detekt gone. The remaining test time is real reconnect
and refresh waits against MockWebServer (a 3 s discovery window, 1 to 2 s back-off, a 2.5 s "not sent again" window),
which virtual time cannot drive while real sockets answer. :emulator-run (src/main of a test module): 276 -> 303 ->
375 lines (the sign-in scenario's tour of every screen in light and dark).

Reproduce: the line count in state.md per module; `flock /tmp/zuhause-gradle.lock ./gradlew test --rerun-tasks`
and `check --rerun-tasks` in a worktree of each commit; test JVM times from `*/build/test-results/*/TEST-*.xml`.
