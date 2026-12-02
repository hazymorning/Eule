# CI and tests: before and after

Before = dev d1ded25, after = dev d68dab5. Sandbox, 4 CPUs, Gradle timed inside the lock (wait for it excluded),
other engineers' builds running between. Lines: Kotlin in src/main against src/test* and src/testFixtures* (state.md).

| | Before | After |
|---|---|---|
| Unit tests (ha-client / layout / design) | 58 (30 / 22 / 6) | 47 (28 / 13 / 6) |
| Test lines ha-client / layout / design / app | 1 225 / 336 / 546 / 1 275 | 1 163 / 209 / 546 / 1 275 |
| Main lines ha-client / layout / design / app | 4 580 / 1 936 / 18 440 / 6 717 | 4 580 / 1 936 / 18 464 / 6 729 |
| Test lines / main lines, total | 3 382 / 31 949 = 10.6 % | 3 193 / 32 012 = 10.0 % |
| Time inside the test JVMs ha-client / layout | 27.0 s / 2.8 s | 14.9 s / 1.7 s |
| `./gradlew test --rerun-tasks`, wall | 36.9, 37.0, 34.2, 34.4 s (one more run failed, log lost) | 20.7 to 27.6 s, median 25.4 s |
| `./gradlew check --rerun-tasks`, wall | 231.0 s | 229.9 s |
| `test --rerun-tasks` ten times in a row | | 10 of 10 green, 470 test runs, 0 failures |

check is dominated by compilation, lint and detekt; the tests are a small part of it. The remaining test time is
real reconnect and refresh waits against MockWebServer (a 3 s discovery window, 1 to 2 s back-off, a 2.5 s
"not sent again" window), which virtual time cannot drive while real sockets answer.
Not counted above: :emulator-run (src/main of a test module) 276 -> 303 lines.

Reproduce: the line count in state.md per module; `flock /tmp/zuhause-gradle.lock ./gradlew test --rerun-tasks`
and `check --rerun-tasks` in a worktree of each commit; test JVM times from `*/build/test-results/*/TEST-*.xml`.
