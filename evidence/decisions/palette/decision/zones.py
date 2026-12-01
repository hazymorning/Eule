"""Sharp-image text zones under the spec's shapes: room card scrim (shape of Scrims.roomCardImage,
strength solved) and the status-bar strip (flat over the inset, fading over 40 dp below).
Prints white-proof bounds and per-photo solves. Usage: python3 -I zones.py <photo dir> <out json>"""
import json, math, os, sys
import numpy as np
from PIL import Image
import importlib.util
spec = importlib.util.spec_from_file_location('p', os.path.join(os.path.dirname(os.path.abspath(__file__)), 'colour.py'))
p = importlib.util.module_from_spec(spec); spec.loader.exec_module(p)

DENS = 2.625
SCRIM = np.array([0x0C, 0x0A, 0x08]) / 255
def shape(t): return np.interp(t, [0, .30, .62, 1], [0, 0, .62 / .78, 1])
ZONE_TOP = 0.70
WHITE = np.array([1., 1, 1])
def over(fg, a, bg): return fg * a + bg * (1 - a)

def warning_on_image():
    # lightest warning tone at h 27 that still reads as warning: L 0.84, C 0.10 (gamut-mapped)
    return p.q8(p.oklch(0.84, 0.10, 27))
WARN = warning_on_image()

def zone_ok(px, s, colours, target):
    a = s * shape(ZONE_TOP)  # the zone's weakest scrim row is its top
    comp = p.q8(over(SCRIM, a, px))
    ymax = p.Y(comp).max()
    for c, alpha in colours:
        y = p.Y(p.q8(over(c, alpha, comp)))       # text with alpha composited over the brightest pixel
        if p.ratio(float(np.min(y)), ymax) < target and p.ratio(p.Y(c), ymax) < target: return False
        # conservative: check text-over-pixel at the brightest pixel
        bright = comp.reshape(-1, 3)[p.Y(comp).reshape(-1).argmax()]
        if p.ratio(p.Y(p.q8(over(c, alpha, bright))), p.Y(bright)) < target: return False
    return True

def solve(px, colours, target=4.6):
    lo, hi = 0.0, 1.0
    if zone_ok(px, 0, colours, target): return 0.0
    for _ in range(14):
        m = (lo + hi) / 2
        if zone_ok(px, m, colours, target): hi = m
        else: lo = m
    return hi

white_px = np.ones((4, 4, 3))
TEXT = [(WHITE, 1.0), (WHITE, 0.94)]
bounds = {
    'card_white_proof_s': round(solve(white_px, TEXT), 3),
    'card_warning_white_proof_s': round(solve(white_px, TEXT + [(WARN, 1.0)]), 3),
    'warning_on_image_hex': '#%02x%02x%02x' % tuple(int(round(v * 255)) for v in WARN),
}
# status bar: flat alpha s over the inset; white icons 3.1:1 against pure white
lo, hi = 0, 1
for _ in range(14):
    m = (lo + hi) / 2
    if p.ratio(1.0, p.Y(p.q8(over(np.zeros(3), m, WHITE)))) >= 3.1: hi = m
    else: lo = m
bounds['status_bar_white_proof_alpha'] = round(hi, 3)
print(bounds)

res = {'bounds': bounds, 'photos': {}}
PH = sys.argv[1]
for f in sorted(x for x in os.listdir(PH) if x.endswith('.jpg')):
    img = Image.open(os.path.join(PH, f)); img.load()
    cw, ch = int(300 * DENS), int(236 * DENS)
    card = p.cover(img, cw, ch)
    zone = card[int(ZONE_TOP * ch):]
    s = solve(zone, TEXT); sw = solve(zone, TEXT + [(WARN, 1.0)])
    top = p.cover(img, int(412 * DENS), int(360 * DENS), 0.35)
    strip = top[:int(32 * DENS)]
    lo, hi = 0, 1
    ymax = p.Y(strip).max()
    for _ in range(14):
        m = (lo + hi) / 2
        if p.ratio(1.0, ymax * 0 + p.Y(p.q8(over(np.zeros(3), m, strip))).max()) >= 3.1: hi = m
        else: lo = m
    res['photos'][f] = {'card_s': round(s, 3), 'card_s_with_warning': round(sw, 3), 'status_bar_alpha': round(hi, 3)}
    print(f, res['photos'][f])
json.dump(res, open(sys.argv[2], 'w'), indent=1)
