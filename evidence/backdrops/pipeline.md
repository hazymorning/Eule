# Backdrop images: the area picture pipeline

2026-12-01, dev 019818a. `BackdropImages` in `:app` (`app/src/main/kotlin/…/backdrop/`) turns the tidy instance's
area pictures into stored backdrop images, using `:design`'s prepare step (`loadBackdropImage`, which calls
`prepareBackdropImage`) and drawing (`RoomBackdrop`, `GeneratedBackdrop`, `RoomCard`, `RoomTile`) unchanged.

## Reproduce

```
cd /home/user/Eule
flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=backdrops -Prender.fontScale=1.0 \
  -Prender.instance=tidy -Prender.dir=/home/user/Eule-workspace/evidence/backdrops/renders
```

- `backdrops.pipeline` deletes `/tmp/zuhause/backdrops/files/<w>x<h>/`, signs in to tidy, runs one `BackdropImages`
  from nothing through `client.image`, measures, then runs a second `BackdropImages` on the same directory. It writes
  `pipeline-<w>x<h>-<theme>.txt` beside the renders and draws a room tile per pictured room plus one generated room.
- `backdrops.room-<room>` draws one room (`RoomBackdrop` or `GeneratedBackdrop`, with its `RoomCard`) from the stored
  files alone: its `BackdropImages` gets a fetch that throws, so a render proves nothing was fetched or prepared.
- `backdrops.room-coldStart` is the living room with its record read but its files not loaded yet: what a cold start
  shows before the image is ready.

Renders (ignored by git) are in `evidence/backdrops/renders/`; `sheet-<theme>-<phone>.png` are contact sheets of
the room renders, the cold start and the pipeline overview.

## Measurements (JVM, Robolectric native graphics, this sandbox; not ART)

Tidy has 4 area pictures (living room, kitchen, bedroom, garden), 60 to 84 KB each as served at `/original`.

| Window | Prepare step alone, per picture (decode the stored crop, `prepareBackdropImage`, hardware copy) | Whole first pass per picture (fetch, crop, prepare, store) | Load stored files (soft PNG, sharp JPEG, bounds) | Second run |
|---|---|---|---|---|
| small, 360 × 640 dp at 2.0 (720 × 1280 px) | 76 to 94 ms, typical 78 to 82 | 111 to 134 ms (dark run); 143 to 364 ms (light run, first in the JVM) | 5 to 12 ms | 0 fetches, files unchanged, records equal; `backdrops.json` read in 1.5 to 3.4 ms |
| large, 448 × 997 dp at 3.0 (1344 × 2991 px) | 283 to 383 ms, typical 285 to 310 | 323 to 428 ms | 51 to 68 ms | 0 fetches, files unchanged, records equal; `backdrops.json` read in 1.4 to 1.9 ms |

- Fetch through the client: 3.3 to 10 ms per picture (local instance).
- The prepare step dominates. It decodes the crop at the full window in px (4.0 Mpx on the large phone) and runs the
  seed, soft layer, solve and bounds over it, so its time grows with the window's pixel count (×4.4 from small to
  large, time ×3.6). The spec's budget is "under 150 ms per image on the emulator"; these JVM numbers are not that
  measurement, but the large-phone JVM time is twice the budget, so the emulator run must measure it (open issue 1).
- "Second run" is a fresh `BackdropImages` on the same directory, `restore()` then `prepare(rooms, changes)`, checked
  after 3 s: no fetch, every file's modification time unchanged, the records equal to the first run's. An unchanged
  picture is never prepared twice; a changed `picture` path gives a new key and is prepared once.
- Files per picture: the crop at the window's aspect, long side ≤ 1440 px (647 × 1440 on the large phone), JPEG
  quality 90: 45 to 55 KB; the soft layer PNG (112 × 250 cells on the large phone): 4 to 14 KB; the bounds: 28.8 KB
  (small) and 56.0 KB (large). `backdrops.json` for 4 records: 1.7 KB.

## What I saw (every PNG viewed)

- **Rooms with a picture, light and dark, both phones.** The sharp top shows the picture's upper part (garden sky
  and trees, kitchen cabinets, bedroom window), the status-bar strip darkens the top, the wash ramp takes over by
  0.62 of the 360 dp region, and below it the soft layer lies under the wash at its floor. In dark the soft layer is
  dark brown/green and the bright top of the picture is cut by the ramp as specified. The room card shows the
  sharp centre crop under the card scrim; its white name is legible on every picture.
- **Room without a picture (dining room).** The generated wash and room face in its slot hue (teal), light and dark.
- **Cold start.** The living room before its files are loaded draws `Backdrop.Generated(record.seed)`: the
  generated wash in the image's own seed (warm rose in light, dark brown in dark), so the cross-fade to the image
  changes texture, not colour. Never blank, never a spinner.
- **Pipeline overview.** Each room tile shows its picture; the generated room shows its wash.
- The tidy pictures are drawn, soft-edged illustrations, so "sharp" looks soft in every render; that is the source.
- Solved fits (`backdrops.json`): `washAlpha` 0 for all four in both themes (rooms never need more than the floor,
  as the spec measured on 13 photos); `roomTopRampEnd` 0.76 light and 0.80 dark, the floor's top values.

## Decisions taken here

- **Full-size picture.** The registry names `/api/image/serve/<id>/512x512`; `:ha-client` now maps `Room.image` to
  `/api/image/serve/<id>/original` (Home Assistant 2026.11.3 `image_upload/__init__.py`, `ImageServeView`: filename
  `original` or `<w>x<h>`; read in the tidy container). Other picture paths are kept as they are.
- **Generated seed order.** Foundations 9.6.3 orders keys by the areas' `created_at`; the registry's list order is not
  that order on tidy (dining room is listed before bedroom but created later). `:ha-client` now carries
  `Room.createdAt` (epoch seconds, `created_at` of `config/area_registry/list`; 0 for areas older than registry
  version 1.7, `helpers/area_registry.py` migration). `generatedRoomSeeds(rooms, changes)` keys server rooms by
  `createdAt` then id, then created rooms in change order, then confirmed proposal rooms, then `more`.
- **Key of an area picture:** a name-based UUID of room id and picture path, so the same picture keeps its files and a
  changed one gets new ones.
- **Window change:** a record for another window size or another `PREPARE_ALGORITHM` is prepared again; an area
  picture's crop is fetched and cropped again (another aspect), a chosen image's crop is reused.
- **Cleanup:** the first pass after `restore()` deletes every record and file that no change, no undo step and no
  room's area picture refers to (and any file without a record). Later passes delete only area pictures that no room
  has any more, because a chosen image may be stored before the change that names it exists.
- **Bounds file:** `LuminanceBounds.encode()`/`decode()` in `:design`, ints (cell, grid, minima, maxima), not the
  6 bytes per cell the palette decision estimated for memory.
- **Token check:** `:app` may hold no number, so the JPEG quality is `Blurs.storedQuality` (90) and the window's dp
  size comes from `:design`'s `Density.windowOf(pixels)`.

## Open issues

1. The prepare step takes 285 to 383 ms per picture on the JVM at 1344 × 2991 px. The emulator run must measure it
   against the 150 ms budget; if it is over, the lever is in `:design` (decode at the stored crop's size rather than
   the window's, or analyse a downscaled copy), not in the pipeline.
2. A picture that downloads but does not decode is fetched again at every `prepare` call (its room keeps the
   generated backdrop). Rare; no back-off was added.
3. `BackdropImagesState` holds the records only. The copy of a picked image (`copy(uri, target)`, its progress and
   `error`) is the later photo-picker work.
4. In dark, the room tiles of the pipeline overview show a thin light line along their top edge (the picture's bright
   top above the tile scrim). Drawing is `:design`'s; nothing here changes it.
