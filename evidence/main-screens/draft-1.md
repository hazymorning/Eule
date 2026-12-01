# Main screens, draft 1 (2026-12-01)

App shell, Home, All rooms and the room with the room transition, on dev 34c3d80..0875d00.

## Renders (looked at)
`flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=home,allRooms,room -Prender.instance=tidy,grown -Prender.theme=light,dark -Prender.fontScale=1.0 -Prender.phone=small -Prender.dir=evidence/main-screens/renders`
Specimens: `home` (connected, offline), `allRooms` (connected), `room` (first, largest). 20 renders; checked as contact sheets at half size.
Seen: greeting, status line (warnings first, lights on), favourites with their room, weather, rooms row with "All rooms" from 6 rooms; the offline notice with "as of"; All rooms by level (tidy) and without headings (grown); room header, room-light bar, groups by topic (tidy Living Room) and room-word groups in More (grown). The harness has no BackdropImages, so every backdrop renders generated.

## Not in draft 1 (on purpose or left for others)
- First-start hint: not shown. It teaches the long press into edit mode, which draft 1 does not have; it returns with edit mode (it needs a stored "dismissed" flag).
- Screen-level error (screens 11.4) not built: signed in with no last known home shows Home's greeting and notice only.
- Room transition, simplified: outline from the card (or the fallback inset), scrim in the scene beneath's backdropTop (the decision says the room's), Home recedes, room content fades and rises, predictive back follows the thumb, touches blocked until content alpha 0.5, a tap on a closing room reopens it. Not built: the picture, name and room-light morph channels, the card foreground copy, the release velocity, status bar polarity, the scroll-back of a partly visible card.
- Climate step (warmer/cooler TalkBack actions), lock code, hold confirmation, status sheet, unavailable sheet and every details sheet: their slots are `{}` in `app/.../card/ControlCards.kt`, `ReadingCards.kt` and `HomeScreen.kt` (`onOpenStatus`).
- Card icons are by type and kind only (no name words, foundations 6.6); switch power and media artist/art are not shown.
