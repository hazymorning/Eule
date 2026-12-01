# Connect and room proposal, draft 1

Built 2026-12-01 on dev (6197af8 .. fad44f7 and the rename after it).

## Renders (looked at: connect permission, looking, found, address with error, first load; proposal tidy and grown; light and dark)
```
flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=connect,proposal -Prender.theme=light,dark \
  -Prender.fontScale=1.0 -Prender.phone=small \
  -Prender.fixtures=/home/user/Eule-workspace/evidence/ha-lab/fixtures -Prender.dir=/tmp/zuhause/connect/renders
```
The proposal renders an instance's recorded home with every room taken away (`withoutRooms`), since neither live
instance has the proposal due. Findings: layout as screens 7 and 8; the proposal lists six rooms on grown and English
rooms on tidy; "Dining Room 1 device: Pendant" on tidy shows a proposal room can hold one shown card after it is
confirmed (the proposal counts units, the line counts shown cards).

## Emulator scenario
`SignInScenario.tidy` (`:emulator-run`): `pm clear`, grant ACCESS_LOCAL_NETWORK, start, "Enter an address",
`http://10.0.2.2:8123`, "Connect", Home Assistant's page ("Log in"), `owner` / `owner-test-password` typed with
`input text`, then "Living Room" on Home, opened, back. Screenshots `SignInScenario_<n>_<step>.png` in the
`emulator-run` artifact under `scenarios/`; a wait that fails leaves `..._missing.png` first. Not run here (no emulator).
