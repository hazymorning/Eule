#!/usr/bin/env bash
# Fetches the font, the icons and the photos used by the direction D mockups into
# /tmp/zuhause (never into the repository), then renders every screen and runs the
# contrast audit. Photos are rendered into the PNGs only and are never committed.
set -euo pipefail
HERE="$(cd "$(dirname "$0")" && pwd)"
A=/tmp/zuhause/design-d
mkdir -p "$A/fonts" "$A/lucide-pkg" /tmp/zuhause/photos/d

# Atkinson Hyperlegible Next, SIL Open Font License 1.1 (Google Fonts, v7)
curl -sS -o "$A/fonts/upright-latin.woff2" "https://fonts.gstatic.com/s/atkinsonhyperlegiblenext/v7/NaPNcYPdHfdVxJw0IfIP0lvYFqijb-UxCtm5_wdGseiJn3o.woff2"
curl -sS -o "$A/fonts/upright-latin-ext.woff2" "https://fonts.gstatic.com/s/atkinsonhyperlegiblenext/v7/NaPNcYPdHfdVxJw0IfIP0lvYFqijb-UxCtm5_wdGseiHn3qmpQ.woff2"
curl -sS -o "$A/fonts/OFL.txt" "https://raw.githubusercontent.com/google/fonts/main/ofl/atkinsonhyperlegiblenext/OFL.txt"

# Lucide icons, ISC licence (npm lucide-static 1.84.0)
curl -sS -o "$A/lucide-pkg/l.tgz" "https://registry.npmjs.org/lucide-static/-/lucide-static-1.84.0.tgz"
tar xzf "$A/lucide-pkg/l.tgz" -C "$A/lucide-pkg"

# Photos from Wikimedia Commons (CC BY 2.0 / CC BY-SA 4.0), 1280 px thumbnails
UA="Mozilla/5.0 (design mockup research)"
P=/tmp/zuhause/photos/d
get() { curl -sS -A "$UA" -o "$P/$1" "$2"; sleep 10; }
get living-yellow.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/f/fa/Cozy_living_room_setting_with_a_yellow_sofa_and_a_coffee_table_adorned_with_cups_and_a_flower_pot.jpg/1280px-Cozy_living_room_setting_with_a_yellow_sofa_and_a_coffee_table_adorned_with_cups_and_a_flower_pot.jpg"
get living-grey.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/3/37/Stylish_living_room_features_a_comfortable_gray_sofa_and_wooden_paneling_under_a_high_ceiling.jpg/1280px-Stylish_living_room_features_a_comfortable_gray_sofa_and_wooden_paneling_under_a_high_ceiling.jpg"
get kitchen.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/4/4e/Cozy_wooden_cabin_interior_with_kitchen.jpg/1280px-Cozy_wooden_cabin_interior_with_kitchen.jpg"
get bedroom.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/3/37/Bed_under_skylight.jpg/1280px-Bed_under_skylight.jpg"
get garden.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/0/0c/Cottage_garden_at_Boreham%2C_Essex%2C_England_1.jpg/1280px-Cottage_garden_at_Boreham%2C_Essex%2C_England_1.jpg"
get house.jpg "https://thumb.wikimedia.org/wikipedia/commons/thumb/2/2e/Walled_garden_and_cottage%2C_Dumfries_House_in_December_sunlight.jpg/1280px-Walled_garden_and_cottage%2C_Dumfries_House_in_December_sunlight.jpg"

# Palette seeds from the photos and the fixture area pictures
python3 -I "$HERE/seeds.py" $P/*.jpg /home/user/Eule-workspace/evidence/ha-lab/fixtures/tidy/images/area-*-original.jpg > "$A/seeds.json"

# Render (Playwright and Chromium are preinstalled globally) and audit
cd "$HERE"
NODE_PATH="$(npm root -g)" PW="$(npm root -g)/playwright" node render.js
NODE_PATH="$(npm root -g)" PW="$(npm root -g)/playwright" node render.js 14-transition
python3 -I audit.py "$A/audit" "$HERE/../contrast.md"
