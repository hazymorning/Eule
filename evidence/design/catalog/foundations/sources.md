# Foundations catalog: renders and sources

Rendered 2026-12-01 from `dev` 74e658e with
`flock /tmp/zuhause-gradle.lock ./gradlew :app:render -Prender.specimen=catalog -Prender.dir=/tmp/zuhause/spec/renders`
(7 pages x light/dark x font scale 1.0/2.0 x small/large phone = 56 PNGs, each as tall as its page).
Every PNG was looked at. Colour values are the placeholder palettes (`palette/PlaceholderPalettes.kt`), not the palette algorithm.

Sources, read 2026-12-01:
- Figtree: https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/Figtree%5Bwght%5D.ttf, 62 712 bytes,
  SHA-256 26ad3db9b31ff7dde67a91ff515d022d2f495cd506590699cf264f0bfe6fb714 (equal to foundations 2.2 and to the file in the release APK).
  Licence: https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/OFL.txt
- Lucide: https://registry.npmjs.org/lucide-static/-/lucide-static-1.84.0.tgz (package.json version 1.84.0, licence ISC);
  `package/LICENSE` shipped as design/src/main/assets/licences/lucide-isc.txt. 110 drawables written by design/icons/convert.py.

Release APK check (assembleRelease, R8 + resource shrinking): assets/licences/figtree-ofl.txt and lucide-isc.txt present;
font/figtree present with the hash above; all 110 icon_* drawables present with their paths (kept by res/raw/keep.xml);
no catalog class in the dex (src/debug only).
