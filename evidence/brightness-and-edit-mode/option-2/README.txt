Brightness and edit-mode interaction, option 2: evidence

prototype/      A throwaway Android project (Compose BOM 2026.11.01, foundation and ui 1.13.0, Robolectric 4.18.1,
                AGP 9.5.3, Kotlin 2.4.21: the product's versions). main/ holds the candidate mechanism (CardInput.kt)
                and a probe screen: a scrolling page with light cards, a lock card, a row of room cards with a
                room-light switch, and optional switch cards. test/ holds GestureScenarios: scripted touches, one
                event per 16 ms frame, the main clock advanced by hand so the long-press and hold timeouts run as
                they would on a phone. Each scenario writes logs/<scenario>.log and then checks the outcome.
                The probe screen's names are prototype names, not glossary names.
undo_prototype.py
                Python: 2000 random move-list sessions. Compares three stored forms of a move with the order the
                user saw, checks snapshot undo, measures JSON sizes.
logs/           Output of the last runs: 14 of 14 scenarios passed (TEST-proto.GestureScenarios.xml) and
                undo-and-move.log.

Rerun (about 30 s once the Gradle cache is warm; never two Gradle builds at once):
  mkdir -p /tmp/zuhause/brightness-and-edit-mode-option-2 && cp -r prototype /tmp/zuhause/brightness-and-edit-mode-option-2/proto
  cp /home/user/Eule/gradlew /tmp/zuhause/brightness-and-edit-mode-option-2/proto/
  mkdir -p /tmp/zuhause/brightness-and-edit-mode-option-2/proto/gradle/wrapper
  cp /home/user/Eule/gradle/wrapper/* /tmp/zuhause/brightness-and-edit-mode-option-2/proto/gradle/wrapper/
  cp /home/user/Eule/gradle/libs.versions.toml /tmp/zuhause/brightness-and-edit-mode-option-2/proto/gradle/
  cd /tmp/zuhause/brightness-and-edit-mode-option-2/proto
  flock /tmp/zuhause-gradle.lock ./gradlew --offline -q :proto:testDebugUnitTest -Dproto.logs=/tmp/zuhause/brightness-and-edit-mode-option-2/logs
  python3 -I /home/user/Eule-workspace/evidence/brightness-and-edit-mode/option-2/undo_prototype.py 7

Sandbox values that differ from a phone (logged at the top of every scenario log):
  long-press timeout 500 ms (Robolectric) against 400 ms (AOSP default, ViewConfiguration.DEFAULT_LONG_PRESS_TIMEOUT)
  touch slop 32 px at density 2.0, that is 16 dp (Robolectric) against 8 dp (AOSP config_viewConfigurationTouchSlop)
  The arbitration logic is the same; how it feels must be checked on a phone.

Not covered here: haptics on a real motor, the system back gesture (it never reaches the app in Robolectric),
TalkBack itself (only the AccessibilityNodeInfo that TalkBack reads is checked), frame timing.
