# Sheets outside edit mode (draft 1)

dev 500bac7. Details sheets for every card family with a sheet (light, climate, cover, media, camera, sensor, detector,
generic), the hold confirm sheet (code field when `Capabilities.needsCode`), the unavailable sheet and the status sheet,
opened from the cards' sheet affordances and the status line. Hosted once over the navigation display
(`sheet/SheetHost.kt`); the open sheet is saved across rotation and process death (`rememberSheets`).

Renders (ignored, reproducible; looked at tidy and grown, light and dark, font 1.0, small phone):

    flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=sheet -Prender.instance=tidy,grown \
      -Prender.theme=light,dark -Prender.fontScale=1.0 -Prender.phone=small -Prender.dir=evidence/sheets/renders

The specimen draws each sheet's content in place (Material's modal is a window of its own); "hold" forces the code
field; "unavailable" on tidy, which has no unavailable card, shows the first card as a stand-in.

Found and fixed while looking: controls named only by their device (Hue group members, a detector's own control)
showed blank names; the More room's heading was blank in the status sheet.

Not covered (the client does not report it yet): climate modes, lamp kelvin range, media volume, previous/next, art
and artist, last-changed times, the battery hint of the unavailable sheet, translated Generic states.
