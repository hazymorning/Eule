#!/usr/bin/env bash
# Fetches the third-party assets direction A renders with. Nothing lands in the repository:
# fonts, icons and photos go to /tmp/zuhause/design-a/ and /tmp/zuhause/photos/.
set -euo pipefail
A=/tmp/zuhause/design-a; P=/tmp/zuhause/photos
mkdir -p "$A/fonts" "$A/lucide/pkg" "$P"
# Instrument Sans (SIL OFL 1.1), variable wdth 75-100, wght 400-700
curl -sL -o "$A/fonts/InstrumentSans[wdth,wght].ttf" "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/InstrumentSans%5Bwdth,wght%5D.ttf"
curl -sL -o "$A/fonts/OFL.txt" "https://raw.githubusercontent.com/google/fonts/main/ofl/instrumentsans/OFL.txt"
# Lucide icons (ISC), static SVGs
(cd "$A/lucide" && npm pack lucide-static@1.84.0 --silent >/dev/null && tar -xzf lucide-static-1.84.0.tgz -C pkg)
# Photos (Unsplash licence): Home, Living Room, Kitchen, Bedroom, Garden
for id in 1600585154340-be6161a56a0c 1502672260266-1c1ef2d93688 1556911220-bff31c812dba 1505693416388-ac5ce068fe85 1558904541-efa843a96f01; do
  curl -sL -o "$P/u-$id.jpg" "https://images.unsplash.com/photo-$id?w=1200&q=80&fm=jpg"
done
python3 -I "$(dirname "$0")/photo_seeds.py" "$A/photo-seeds.json" "$P"/u-*.jpg
echo "Render: cd $(dirname "$0") && NODE_PATH=\$(npm root -g) node render.js"
