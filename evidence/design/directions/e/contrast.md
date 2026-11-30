# Computed contrast, direction E

Every text run and every essential icon on every render, measured against the rendered backdrop at its worst pixel (text hidden with a transparent text fill, icons hidden, page re-rendered at 2x, then each glyph box scanned). Needed: 4.5:1 for text, 3:1 for text of 24 dp and above (18.66 dp bold) and for essential icons. Status bar and gesture bar are system UI and not checked; storyboard captions are annotations.

| render | checked | below | worst (ratio / needed) |
|---|---|---|---|
| 01-home-light | 42 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 02-home-dark | 42 | 0 | 5.5:1 / 4.5 (text "22.1° · 1 light on") |
| 03-home-photo | 42 | 0 | 4.64:1 / 4.5 (text "Favourites") |
| 04-home-grown | 41 | 0 | 4.89:1 / 4.5 (text "3 Lichter an") |
| 08-cards-states-light | 158 | 0 | 5.1:1 / 4.5 (text "Off") |
| 08-cards-states-dark | 158 | 0 | 5.66:1 / 4.5 (text "Light didn’t respond") |
| 08-cards-sizes-1-light | 38 | 0 | 4.29:1 / 3 (icon "light.living_room_ceiling") |
| 08-cards-sizes-2-light | 36 | 0 | 5.89:1 / 4.5 (text "Carbon dioxide") |
| 08-cards-sizes-1-dark | 38 | 0 | 4:1 / 3 (icon "light.living_room_ceiling") |
| 08-cards-sizes-2-dark | 36 | 0 | 7.12:1 / 4.5 (text "Carbon dioxide") |
| 05-all-rooms | 34 | 0 | 4.85:1 / 4.5 (text "Lights off") |
| 06-room-light | 30 | 0 | 5.98:1 / 4.5 (text "Off") |
| 06-room-light-full | 30 | 0 | 5.98:1 / 4.5 (text "Off") |
| 07-room-dark-photo | 22 | 0 | 5.17:1 / 4.5 (text "21.3° · 46%") |
| 09-light-sheet | 18 | 0 | 8.26:1 / 4.5 (text "Living Room") |
| 10-sheets-climate | 11 | 0 | 5.7:1 / 4.5 (text "Heat") |
| 10-sheets-cover | 10 | 0 | 8.25:1 / 4.5 (text "Office") |
| 10-sheets-media | 11 | 0 | 9.07:1 / 4.5 (text "Living Room") |
| 11-edit-home | 66 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 11-edit-home-backdrop | 22 | 0 | 8.25:1 / 4.5 (text "Home") |
| 11-edit-home-reset | 18 | 0 | 7.02:1 / 4.5 (text "2 changes: favourites order, one pin") |
| 12-edit-room | 56 | 0 | 5.7:1 / 4.5 (text "Done") |
| 12-edit-room-card | 29 | 0 | 5.7:1 / 4.5 (text "Small") |
| 12-edit-room-backdrop | 20 | 0 | 7.01:1 / 4.5 (text "3 changes: one hidden, one resized, a na") |
| 13-add-card | 34 | 0 | 8.26:1 / 4.5 (text "To Living Room") |
| 14-transition | 84 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 15-states-reconnecting | 42 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 15-states-offline | 43 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 15-states-error | 26 | 0 | 5.43:1 / 4.5 (text "Light didn’t respond") |
| 15-states-unavailable | 29 | 0 | 7.12:1 / 4.5 (text "Aus") |
| 15-states-empty-room | 8 | 0 | 5.7:1 / 4.5 (text "Add card") |
| 15-states-first-start | 46 | 0 | 4.86:1 / 4.5 (text "21.3° · 1 light on") |
| 16-home-font-200 | 15 | 0 | 4.29:1 / 3 (icon "light.living_room_ceiling") |
| 17-lock-hold | 25 | 0 | 5.18:1 / 4.5 (text "Hold to unlock") |

Total: 1360 measured, 0 below the requirement.
