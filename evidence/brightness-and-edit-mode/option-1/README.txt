Brightness and edit-mode interaction, option 1. Evidence index.

prototype/   Throwaway Compose project (Compose BOM 2026.11.01 = foundation/ui 1.13.0, Robolectric 4.18.1, native
             graphics, w411dp-h891dp-xxhdpi). It builds a Home-like screen: a vertically scrolling page, a light
             card and a lock card side by side, a HorizontalPager room row with room cards and room-light buttons,
             a switch card, and a long filler. The gesture modifiers in Gestures.kt are the ones the proposal
             specifies (brightnessDrag, pickUp with awaitStillPress, grip, hold, longPressAnywhere).
             Built in /tmp/zuhause/brightness-and-edit-mode/proto with gradlew and gradle/wrapper copied from
             /home/user/Eule (Gradle 9.9.3) and local.properties sdk.dir=/opt/android-sdk; run with
             flock /tmp/zuhause-gradle.lock ./gradlew --no-daemon :app:testDebugUnitTest
             18 scenarios, all completed. The test clock is advanced by hand (autoAdvance = false).
             Robolectric reports touch slop 48 px = 16 dp and a long-press timeout of 500 ms; AOSP's defaults
             are 8 dp and 400 ms. Arbitration depends on which detector crosses its threshold first and on the
             angle rule, not on these values, so the outcomes carry over; the times do not.
logs/        One file per scenario. ">>" lines are the scenario's own observations; "# end" is the final state;
             the event log lists callbacks, haptics and commands with the test clock in ms.
             *-before-slop-rule.log: the same scenarios with Compose's stock long-press wait
             (detectDragGesturesAfterLongPress), kept to show the defect the slop rule fixes.
             The brightness commands go to a stand-in that answers after 120 ms and spaces commands 150 ms
             apart, conflated to one in flight (as all three architecture options specify).
             Draw counts are not meaningful under Robolectric's paused looper and are not used.
sources.txt  Every source read, with the lines relied on.
