Room transition, option 1 (Navigation 3 + SharedTransitionLayout). Evidence index.

prototype/   Throwaway Compose project (Navigation 3 1.2.2, Compose BOM 2026.11.01, Robolectric 4.18.1 native graphics).
             Built in /tmp/zuhause/room-transition/proto with the repository's toolchain; run with
             flock /tmp/zuhause-gradle.lock ./gradlew --no-daemon :app:testDebugUnitTest
             (copy gradlew and gradle/wrapper from /home/user/Eule, the Gradle 9.9.3 wrapper; local.properties sdk.dir=/opt/android-sdk).
             Test clock advanced 16 ms per frame by hand; back gestures injected with DirectNavigationEventInput.
logs/        One line per frame: bounds in px (left top width height) of the room's container, backdrop and name,
             the card's name, and which composables recomposed in that frame. "#" lines are notes and results.
             open, pop, gesture-linear, gesture-spring, interrupt (with the popped-room fix), interrupt-ghost (without),
             taps (with the hit area), taps-nohitarea (without), removed (animator duration scale 0).
renders/     Contact sheets made from the prototype's PNG renders (1233 x 2673 px, w411dp-h891dp-xxhdpi).
sources.txt  Exact source lines and pages relied on.
