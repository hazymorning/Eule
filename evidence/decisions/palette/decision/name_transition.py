"""Travelling name over a photo in light theme: per-frame polarity by higher worst-case contrast,
and how much per-frame name scrim would be needed. Simplified choreography (the room-transition
decision owns the real one): bounds lerp card -> screen, card scrim fades with 1 - p, room-top tone
ramp and mask fade in with p, the name box lerps from the card's text zone to the title block.
Usage: python3 -I name_transition.py <photo dir> <out json>"""
import json, math, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import importlib.util
spec = importlib.util.spec_from_file_location('p', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'colour.py'))
p = importlib.util.module_from_spec(spec); spec.loader.exec_module(p)

PH, OUT = sys.argv[1], sys.argv[2]
W, H = 412, 915
res = {}
for f in sorted(x for x in os.listdir(PH) if x.endswith('.jpg')):
    img = Image.open(os.path.join(PH, f)); img.load()
    hue, cs = p.seed_of(img)
    pal = p.room_palette(hue, cs, 'light')
    white = np.array([0.98, 0.98, 0.98]); ink = pal['ink']
    yw, yi = p.Y(white), p.Y(ink)
    full = p.cover(img, W, 360, 0.35)               # room top at rest, 1 px = 1 dp
    card = p.cover(img, 300, 236)
    worst_pick, scrim_needed = 99, 0.0
    for k in range(17):
        t = k / 16
        cw, ch = 300 + (W - 300) * t, 236 + (360 - 236) * t
        cx, cy = 20 * (1 - t), 300 * (1 - t)        # card sits at y = 300 dp on Home
        im = np.asarray(Image.fromarray((full * 255).astype(np.uint8)).resize((int(cw), int(ch))), float) / 255
        yy = np.linspace(0, 1, int(ch))[:, None, None]
        scrim = 0.6 * np.interp(yy, [0, .5, 1], [0, .795, 1]) * (1 - t)
        ramp = np.clip((yy - .28) / .34, 0, 1) * 0.76 * t
        comp = im * (1 - scrim)
        comp = comp * (1 - ramp) + pal['wallTop'] * ramp
        # name box: from card text zone (x 20..220, y 0.72..0.82 of card) to title block (0.66..0.78 of 360)
        y0 = (0.72 * (1 - t) + 0.66 * t); y1 = (0.82 * (1 - t) + 0.78 * t)
        zone = comp[int(y0 * ch):int(y1 * ch), 20:220]
        ymax, ymin = p.Y(zone).max(), p.Y(zone).min()
        cw_ = p.ratio(yw, ymax); ci_ = p.ratio(yi, ymin)
        best = max(cw_, ci_)
        worst_pick = min(worst_pick, float(best))
        def need(colour_y, veil, light):
            lo, hi = 0.0, 1.0
            def ok(m):
                c = zone * (1 - m) + veil * m
                y = p.Y(c)
                return p.ratio(colour_y, y.max() if not light else y.min()) >= 3.1
            if ok(0): return 0.0
            for _ in range(12):
                m = (lo + hi) / 2
                if ok(m): hi = m
                else: lo = m
            return hi
        dark_veil = need(yw, np.array([0.047, 0.039, 0.031]), False)
        light_veil = need(yi, pal['wallTop'], True)
        scrim_needed = max(scrim_needed, min(dark_veil, light_veil))
    res[f] = {'min_contrast_of_better_colour': round(worst_pick, 2), 'name_veil_needed': round(scrim_needed, 3)}
    print(f, res[f])
json.dump(res, open(OUT, 'w'), indent=1)
