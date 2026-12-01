# Foundations catalog: renders and sources

Rendered 2026-12-01 from `local/design-a-r1` 2740cd3 (integrated into `dev` as the same patches) with
`python3 evidence/design/catalog/render-matrix.py typeRamp spacing radii strokes icons`
(the script runs `./gradlew :app:render` through the Gradle lock; it empties each page's earlier PNGs first).

Pages (foundations 15, components 9): `typeRamp` (every style, then every style again with
fontWeightAdjustment 300), `spacing`, `radii`, `strokes` (every `Strokes` token, solid widths solid,
`DashedStroke`s dashed), `icons` (`set`, `sizes`), on `generatedSage` in the reference matrix:
light and dark; 1.0 and 2.0 on the small and large phone; 1.3 on the small phone.
Colours are the palette algorithm's (foundations 9.6), not placeholders.

Sources, read 2026-12-01 (unchanged since the first foundations build):
- Figtree: https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/Figtree%5Bwght%5D.ttf, 62 712 bytes,
  SHA-256 26ad3db9b31ff7dde67a91ff515d022d2f495cd506590699cf264f0bfe6fb714.
  Licence: https://raw.githubusercontent.com/google/fonts/main/ofl/figtree/OFL.txt
- Lucide: https://registry.npmjs.org/lucide-static/-/lucide-static-1.84.0.tgz (version 1.84.0, licence ISC);
  `package/LICENSE` shipped as design/src/main/assets/licences/lucide-isc.txt.
- Bold text: Compose's Android font resolver adds `Configuration.fontWeightAdjustment` to every weight
  (clamped to 1000); the type ramp's second half draws each style at weight + 300 to show it.
