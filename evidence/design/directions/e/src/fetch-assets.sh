#!/usr/bin/env bash
# Fetches the third-party assets the mockups render with. None of them is committed.
# Font:  Figtree (SIL OFL 1.1), https://github.com/google/fonts/tree/main/ofl/figtree
# Icons: lucide-static 1.84.0 (ISC), https://registry.npmjs.org/lucide-static
# Photos: Pexels licence (free to use), rendered into PNGs only.
set -euo pipefail
A=/tmp/zuhause/direction-e
mkdir -p "$A/fonts" "$A/icons" /tmp/zuhause/photos/use
curl -sf -o "$A/fonts/figtree-latin.woff2" https://fonts.gstatic.com/s/figtree/v9/_Xms-HUzqDCFdgfMm4S9DQ.woff2
curl -sf -o "$A/fonts/figtree-latin-ext.woff2" https://fonts.gstatic.com/s/figtree/v9/_Xms-HUzqDCFdgfMm4q9DbZs.woff2
curl -sf -o "$A/icons/lucide.tgz" https://registry.npmjs.org/lucide-static/-/lucide-static-1.84.0.tgz
mkdir -p "$A/icons/pkg" && tar xzf "$A/icons/lucide.tgz" -C "$A/icons/pkg"
px() { curl -sf -A 'Mozilla/5.0' -o "/tmp/zuhause/photos/use/$2" "https://images.pexels.com/photos/$1/pexels-photo-$1.jpeg?auto=compress&cs=tinysrgb&w=1200"; }
px 1029599 home-house.jpg   # house with autumn garden
px 2079246 living.jpg       # living room, warm
px 1080721 kitchen.jpg      # white kitchen
px 271624 bedroom.jpg       # bedroom
python3 -I "$(dirname "$0")/photo-seeds.py" /tmp/zuhause/photos/use "$A/photo-seeds.json"
# then: cd src && NODE_PATH=$(npm root -g) node render.js
