#!/usr/bin/env bash
# Fetches the third-party assets the mockups use into /tmp (never into this folder, never committed):
# Figtree (OFL 1.1) and Lucide icons (ISC) from npm, and a few Unsplash photos (Unsplash License).
set -euo pipefail
V=/tmp/zuhause/direction-b/vendor
P=/tmp/zuhause/photos
mkdir -p "$V/lucide" "$V/figtree" "$P"
cd "$V"
npm pack lucide-static@1.84.0 @fontsource-variable/figtree@5.3.0 >/dev/null
tar xzf lucide-static-1.84.0.tgz -C lucide
tar xzf fontsource-variable-figtree-5.3.0.tgz -C figtree
get() { curl -sSf -o "$P/$1" "https://images.unsplash.com/$2?w=1000&q=80&fm=jpg"; }
get home-dusk.jpg photo-1600585154340-be6161a56a0c
get home-day.jpg photo-1572120360610-d971b9d7767c
get living.jpg photo-1600210492486-724fe5c67fb0
get kitchen.jpg photo-1484154218962-a197022b5858
get dining.jpg photo-1617806118233-18e1de247200
get bedroom-dark.jpg photo-1616594039964-ae9021a400a0
get bedroom.jpg photo-1505693416388-ac5ce068fe85
get kids.jpg photo-1615874959474-d609969a20ed
get garden.jpg photo-1585320806297-9794b3e4eeae
cd "$P"
python3 -I "$(dirname "$(readlink -f "$0")")/photo_palette.py" /tmp/zuhause/direction-b/photo-keys.json \
  home-dusk.jpg home-day.jpg living.jpg kitchen.jpg dining.jpg bedroom-dark.jpg bedroom.jpg kids.jpg garden.jpg >/dev/null
echo "assets ready"
