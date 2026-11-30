# Contrast audit, direction D

Computed by `src/audit.py` on the rendered PNGs: every text run and icon is compared with every pixel of the backdrop behind it (text and icons removed), and the worst pixel decides. Text 4.5:1, large text (24 dp, or 18.66 dp bold) and icons 3:1.

| screen | worst element | kind | worst ratio | needed |
|---|---|---|---|---|
| 01-home-light | Cloudy | text | 5.99 | 4.5 |
| 02-home-dark | Ceiling | text | 7.03 | 4.5 |
| 03-home-photo | Good evening | text | 4.86 | 4.5 |
| 04-home-grown | 2° | text | 5.93 | 4.5 |
| 05-all-rooms | Outside | text | 5.82 | 4.5 |
| 06-room-light-full | Music and TV | text | 5.81 | 4.5 |
| 06-room-light | Scenes | text | 5.75 | 4.5 |
| 07-room-dark-photo | 18:42 | text | 5.17 | 4.5 |
| 08-cards-1-small-light | Front Door Camera | text | 5.55 | 4.5 |
| 08-cards-10-states-dark | Didn’t respond | text | 6.65 | 4.5 |
| 08-cards-2-small-dark | Front Door Camera | text | 5.55 | 4.5 |
| 08-cards-3-wide | Front Door Camera | text | 5.47 | 4.5 |
| 08-cards-4-large-a | Scene | text | 5.82 | 4.5 |
| 08-cards-5-large-b | Generic | text | 5.82 | 4.5 |
| 08-cards-6-states-a | Pending | text | 5.71 | 4.5 |
| 08-cards-7-states-b | Pending | text | 5.71 | 4.5 |
| 08-cards-8-states-c | Pending | text | 5.71 | 4.5 |
| 08-cards-9-states-d | Front Door Camera | text | 5.55 | 4.5 |
| 09-light-sheet | Living Room | text | 7.81 | 4.5 |
| 10-sheet-climate | Living Room · now 20.6° | text | 7.81 | 4.5 |
| 10-sheet-cover | Living Room | text | 7.81 | 4.5 |
| 10-sheet-media | Living Room | text | 7.81 | 4.5 |
| 11-edit-home | Rooms | text | 5.93 | 4.5 |
| 11b-edit-home-accent | Calm colour | text | 5.76 | 4.5 |
| 12-edit-room | Lights | text | 6.21 | 4.5 |
| 12b-edit-card | Light · Living Room | text | 7.81 | 4.5 |
| 13-add-card | 7 of 172 controls | text | 7.81 | 4.5 |
| 14-transition-frame-1 | Cloudy | text | 5.99 | 4.5 |
| 14-transition-frame-4 | Scenes | text | 5.75 | 4.5 |
| 15a-reconnecting | Cloudy | text | 5.99 | 4.5 |
| 15b-offline | ic  | icon | 4.92 | 3.0 |
| 15c-error | Scenes | text | 5.75 | 4.5 |
| 15d-unavailable | Licht und Geräte | text | 6.15 | 4.5 |
| 15e-empty-room | Add any control from Home Assistant. | text | 6.04 | 4.5 |
| 15f-first-start | homeassistant.local:8123 | text | 6.10 | 4.5 |
| 16-home-font-200 | ic  | icon | 4.94 | 3.0 |
| 17-lock-hold | Home Assistant confirms. Locking again t | text | 5.76 | 4.5 |

Elements below their threshold: 0

