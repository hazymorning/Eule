"""Prototype of the palette decision (E's role table + challenge amendments).

Usage: python3 -I proto.py <photo dir> <out dir>
Writes report.json, generated-*.png (no third-party content) and local/*.jpg (photo renders).
Geometry in dp; the phone is 412 x 915 dp at density 2.625 (1081 x 2402 px).
"""
import json, math, os, sys
import numpy as np
from PIL import Image

PH, OUT = sys.argv[1], sys.argv[2]
LEVER = len(sys.argv) > 3
os.makedirs(os.path.join(OUT, 'local'), exist_ok=True)
W_DP, H_DP, DENS = 412, 915, 2.625

# ---------- colour maths (Ottosson OKLab, WCAG 2.2 luminance) ----------
M1 = np.array([[0.4122214708, 0.5363325363, 0.0514459929], [0.2119034982, 0.6806995451, 0.1073969566], [0.0883024619, 0.2817188376, 0.6299787005]])
M2 = np.array([[0.2104542553, 0.7936177850, -0.0040720468], [1.9779984951, -2.4285922050, 0.4505937099], [0.0259040371, 0.7827717662, -0.8086757660]])
M2i = np.linalg.inv(M2); M1i = np.linalg.inv(M1)
def lin(v): v = np.asarray(v, float); return np.where(v <= 0.04045, v / 12.92, ((v + 0.055) / 1.055) ** 2.4)
def gam(v): v = np.clip(np.asarray(v, float), 0, 1); return np.where(v <= 0.0031308, 12.92 * v, 1.055 * v ** (1 / 2.4) - 0.055)
def srgb_to_oklab(rgb): return np.cbrt(lin(rgb) @ M1.T) @ M2.T
def oklab_to_lin(lab): return ((lab @ M2i.T) ** 3) @ M1i.T
def Y(rgb): l = lin(rgb); return l[..., 0] * 0.2126 + l[..., 1] * 0.7152 + l[..., 2] * 0.0722
def ratio(y1, y2): a, b = np.maximum(y1, y2), np.minimum(y1, y2); return (a + 0.05) / (b + 0.05)

def oklch(L, C, h):
    """Gamut-mapped by chroma bisection (keeps L and h); returns encoded sRGB in 0..1."""
    def tolin(c): r = math.radians(h); return oklab_to_lin(np.array([L, c * math.cos(r), c * math.sin(r)]))
    rgb = tolin(C)
    if rgb.min() < -1e-4 or rgb.max() > 1 + 1e-4:
        lo, hi = 0.0, C
        for _ in range(24):
            mid = (lo + hi) / 2
            x = tolin(mid)
            if x.min() >= -1e-4 and x.max() <= 1 + 1e-4: lo = mid
            else: hi = mid
        rgb = tolin(lo)
    return gam(rgb)
def q8(rgb): return np.round(np.asarray(rgb) * 255) / 255

def solve_ink(L, C, h, bgs, target, d):
    l = L
    for _ in range(200):
        c = q8(oklch(l, C, h))
        if all(ratio(Y(c), Y(b)) >= target for b in bgs): return c, l
        l += d * 0.005
    return q8(oklch(l, C, h)), l

# ---------- chroma cap, hue dependent (challenge 5) ----------
CAP, CAP_VIOLET = 0.05, 0.018
def chroma_cap(h):
    h %= 360
    if 290 <= h <= 310: return CAP_VIOLET
    if 260 < h < 290: return CAP + (CAP_VIOLET - CAP) * (h - 260) / 30
    if 310 < h < 330: return CAP_VIOLET + (CAP - CAP_VIOLET) * (h - 310) / 20
    return CAP

def room_palette(h, cs, theme):
    cs = min(cs, chroma_cap(h))
    p = {}
    if theme == 'light':
        p['wallTop'] = q8(oklch(.935, .55 * cs, h)); p['wallBottom'] = q8(oklch(.90, .75 * cs, h))
        p['panel'] = q8(oklch(.865, .7 * cs, h)); p['panelPressed'] = q8(oklch(.82, .75 * cs, h))
        p['sheet'] = q8(oklch(.97, .3 * cs, h)); p['field'] = q8(oklch(.915, .45 * cs, h))
        p['cardTop'] = q8(oklch(.85, cs, h)); p['cardBottom'] = q8(oklch(.79, 1.1 * cs, h))
        p['ink'] = q8(oklch(.20, min(.03, .5 * cs), h))
        p['ink2'], p['ink2L'] = solve_ink(.46, min(.03, .6 * cs), h, [p[k] for k in ('panel', 'panelPressed', 'wallBottom', 'sheet', 'cardBottom', 'field')], 4.6, -1)
        p['outline'], _ = solve_ink(.6, .3 * cs, h, [p[k] for k in ('panel', 'wallTop', 'wallBottom', 'sheet')], 3.0, -1)
    else:
        p['wallTop'] = q8(oklch(.275, .5 * cs, h)); p['wallBottom'] = q8(oklch(.215, .55 * cs, h))
        p['panel'] = q8(oklch(.325, .45 * cs, h)); p['panelPressed'] = q8(oklch(.375, .5 * cs, h))
        p['sheet'] = q8(oklch(.255, .4 * cs, h)); p['field'] = q8(oklch(.33, .4 * cs, h))
        p['cardTop'] = q8(oklch(.43, .85 * cs, h)); p['cardBottom'] = q8(oklch(.355, .85 * cs, h))
        p['ink'] = q8(oklch(.97, min(.012, .3 * cs), h))
        p['ink2'], p['ink2L'] = solve_ink(.80, min(.02, .4 * cs), h, [p[k] for k in ('panel', 'panelPressed', 'wallTop', 'sheet', 'cardTop', 'field')], 4.6, +1)
        p['outline'], _ = solve_ink(.6, .3 * cs, h, [p[k] for k in ('panel', 'wallTop', 'wallBottom', 'sheet')], 3.0, +1)
    p['cs'] = cs
    return p

# ---------- seed: E's k-means rule ----------
def seed_of(img):
    small = np.asarray(img.convert('RGB').resize((64, 48), Image.BILINEAR), float) / 255
    px = srgb_to_oklab(small.reshape(-1, 3))
    order = np.lexsort((px[:, 2], px[:, 1], px[:, 0]))
    k = 6
    cent = px[order[[int((i + 0.5) * len(px) / k) for i in range(k)]]].copy()
    for _ in range(20):
        d = ((px[:, None, :] - cent[None]) ** 2).sum(-1); lab = d.argmin(1)
        new = np.array([px[lab == i].mean(0) if (lab == i).any() else cent[i] for i in range(k)])
        if np.allclose(new, cent): break
        cent = new
    n = np.bincount(lab, minlength=k)
    cl = [(n[i], cent[i][0], math.hypot(cent[i][1], cent[i][2]), math.degrees(math.atan2(cent[i][2], cent[i][1])) % 360) for i in range(k)]
    cl.sort(key=lambda c: -c[0])
    ok = [c for c in cl if c[2] > 0.02 and 0.25 < c[1] < 0.92]
    if ok: return ok[0][3], ok[0][2]
    return cl[0][3], 0.01

# ---------- soft layer (baked at 4 dp per soft pixel) ----------
SOFT_DP = 4
def box_blur(a, r, axis):
    pad = [(0, 0)] * a.ndim; pad[axis] = (r, r)
    b = np.pad(a, pad, mode='edge'); c = np.cumsum(b, axis=axis, dtype=float)
    c = np.concatenate([np.zeros_like(np.take(c, [0], axis=axis)), c], axis=axis)
    n = a.shape[axis]
    return (np.take(c, np.arange(2 * r + 1, 2 * r + 1 + n), axis=axis) - np.take(c, np.arange(0, n), axis=axis)) / (2 * r + 1)
def gauss_box(a, sigma_px):
    # three box passes approximating a Gaussian of the given sigma (Kovesi/Wells)
    wi = math.sqrt(12 * sigma_px ** 2 / 3 + 1); r = max(1, int(round((wi - 1) / 2)))
    for _ in range(3):
        a = box_blur(box_blur(a, r, 0), r, 1)
    return a, r
def cover(img, w, h, focus_y=0.5):
    iw, ih = img.size; s = max(w / iw, h / ih)
    nw, nh = int(math.ceil(iw * s)), int(math.ceil(ih * s))
    im = img.resize((nw, nh), Image.LANCZOS)
    x0 = (nw - w) // 2; y0 = int((nh - h) * focus_y)
    return np.asarray(im.crop((x0, y0, x0 + w, y0 + h)).convert('RGB'), float) / 255
def saturate(rgb, s):
    l = lin(rgb); y = (l @ np.array([0.2126, 0.7152, 0.0722]))[..., None]
    return gam(y + (l - y) * s)  # saturation in linear light around luminance (ColorMatrix-like)

def soft_layer(img, theme, pal, kind):
    sw, sh = math.ceil(W_DP / SOFT_DP), math.ceil(H_DP / SOFT_DP)
    a = cover(img, sw, sh)
    sigma_dp = 30 if kind == 'room' else 22
    a, r = gauss_box(a, sigma_dp / SOFT_DP)
    a = saturate(a, 0.85 if kind == 'room' else 0.95)
    if kind == 'room': f0, f1 = (0.76, 0.82) if theme == 'light' else (0.80, 0.82)
    else: f0, f1 = 0.60, 0.70
    return a, (f0, f1), r

def tone(a, pal, floor_top, floor_bot, uplift):
    sh = a.shape[0]; t = np.linspace(0, 1, sh)[:, None, None]
    wall = pal['wallTop'] * (1 - t) + pal['wallBottom'] * t   # live gradient lerp in encoded sRGB
    alpha = np.maximum(floor_top + (floor_bot - floor_top) * t, uplift)
    return q8(a * (1 - alpha) + wall * alpha)                # stored 8-bit

def worst(img_rgb, ink):
    y = Y(img_rgb); yi = Y(ink)
    return float(ratio(yi, y.min() if yi > y.max() else y.max()).min()) if False else float(min(ratio(yi, y.min()), ratio(yi, y.max())))

def solve_uplift(a, pal, f0, f1, inks, target=4.6):
    """Smallest uniform alpha a* so that alpha(y) = max(floor(y), a*) holds every ink at target."""
    def ok(u): t = tone(a, pal, f0, f1, u); return all(worst(t, i) >= target for i in inks)
    if ok(0): return 0.0
    lo, hi = 0.0, 1.0
    for _ in range(12):
        m = (lo + hi) / 2
        if ok(m): hi = m
        else: lo = m
    return hi

# ---------- sharp image zones ----------
def scrim_profile(t):  # E's card scrim 0 -> 62% -> 78% as a shape, normalised to 1 at the bottom
    return np.interp(t, [0, 0.5, 1], [0, 0.62 / 0.78, 1])

def solve_card_scrim(sharp_px, text_top_frac, target=4.6):
    """sharp_px: card image at device px. Text zone = bottom (1 - text_top_frac). Scrim black, profile scaled by s."""
    h = sharp_px.shape[0]; t = np.linspace(0, 1, h)[:, None, None]
    prof = scrim_profile(t)
    zone = slice(int(text_top_frac * h), h)
    white = np.array([0.98, 0.98, 0.98]); yw = Y(white)
    def ok(s):
        comp = q8(sharp_px * (1 - s * prof))
        return ratio(yw, Y(comp[zone]).max()) >= target
    lo, hi = 0.0, 1.0 / 0.78 * 0.78 / 1.0 * 1.0
    if ok(0): return 0.0
    for _ in range(14):
        m = (lo + hi) / 2
        if ok(m): hi = m
        else: lo = m
    return hi  # alpha at the bottom of the card

def room_top_composite(sharp, soft_toned, pal, theme, ramp_end_alpha):
    """E's geometry: sharp 360 dp, tone ramp 28%->62% to wallTop at ramp_end_alpha, mask 1 until 42% then to 0 at 100%."""
    hpx = sharp.shape[0]; t = np.linspace(0, 1, hpx)[:, None, None]
    ramp = np.clip((t - 0.28) / (0.62 - 0.28), 0, 1) * ramp_end_alpha
    top = sharp * (1 - ramp) + pal['wallTop'] * ramp
    mask = np.clip(1 - (t - 0.42) / (1 - 0.42), 0, 1) * (t >= 0.42) + (t < 0.42)
    return q8(top * mask + soft_toned * (1 - mask))

def upscale(a, w, h):
    im = Image.fromarray((np.clip(a, 0, 1) * 255).round().astype(np.uint8))
    return np.asarray(im.resize((w, h), Image.BILINEAR), float) / 255

# ---------- run ----------
report = {'generated': {}, 'photos': {}}
SLOTS = [i * 30 + 15 for i in range(12)]
GEN_C = 0.032

# generated: analytic checks incl. sRGB-lerp midpoints of the live wall gradient
def gen_checks(h, theme):
    p = room_palette(h, GEN_C, theme)
    mids = [p['wallTop'] * (1 - s) + p['wallBottom'] * s for s in np.linspace(0, 1, 33)]
    out = {'cs': round(p['cs'], 4), 'ink2L': round(p['ink2L'], 3)}
    for ink in ('ink', 'ink2', 'outline'):
        out[ink + '_wall_min'] = round(min(float(ratio(Y(p[ink]), Y(q8(m)))) for m in mids), 2)
        out[ink + '_panel'] = round(float(ratio(Y(p[ink]), Y(p['panel']))), 2)
    out['ink_card_face'] = round(min(float(ratio(Y(p['ink']), Y(p[k]))) for k in ('cardTop', 'cardBottom')), 2)
    out['wall_codes_green'] = int(round(abs(p['wallTop'][1] - p['wallBottom'][1]) * 255))
    return p, out

tiles = {}
for theme in ('light', 'dark'):
    row = []
    for h in SLOTS:
        p, o = gen_checks(h, theme)
        report['generated'][f'{theme}-{h}'] = o
        # tile 120 x 260 dp: live wall gradient with output-resolution dither, a panel, a room-card face, ink lines
        tw, th = 120, 260
        t = np.linspace(0, 1, th)[:, None, None]
        wall_lin = p['wallTop'] * (1 - t) + p['wallBottom'] * t
        rng = np.random.default_rng(h)
        wall = np.floor(np.broadcast_to(wall_lin, (th, tw, 3)) * 255 + rng.random((th, tw, 3))) / 255
        tile = wall.copy()
        tile[150:214, 10:110] = p['panel']
        g = np.linspace(0, 1, 50)[:, None, None]
        tile[80:130, 10:110] = p['cardTop'] * (1 - g) + p['cardBottom'] * g
        tile[20:30, 10:90] = p['ink']; tile[38:44, 10:70] = p['ink2']
        tile[96:104, 18:80] = p['ink']; tile[166:174, 18:80] = p['ink']; tile[182:188, 18:60] = p['ink2']
        tile[230:236, 10:50] = p['outline']
        row.append(tile)
        row.append(np.ones((th, 4, 3)) * (0.5))
    tiles[theme] = np.concatenate(row[:-1], 1)
sheet = np.concatenate([tiles['light'], np.ones((8, tiles['light'].shape[1], 3)) * 0.5, tiles['dark']], 0)
Image.fromarray((sheet * 255).round().astype(np.uint8)).resize((sheet.shape[1] * 2, sheet.shape[0] * 2), Image.NEAREST).save(os.path.join(OUT, 'generated-slots.png'))

# hue-cap curve and violet photo seeds (synthetic)
report['hue_cap'] = {str(h): round(chroma_cap(h), 4) for h in range(240, 345, 5)}

photos = sorted(f for f in os.listdir(PH) if f.lower().endswith(('.jpg', '.jpeg')))
for f in photos:
    img = Image.open(os.path.join(PH, f)); img.load()
    hue, cs = seed_of(img)
    r = {'seed_h': round(hue, 1), 'seed_c': round(cs, 4), 'cap': round(chroma_cap(hue), 4)}
    panels = []
    for theme in ('light', 'dark'):
        pal = room_palette(hue, cs, theme)
        inks = [pal['ink'], pal['ink2']]
        for kind in ('room', 'home'):
            a, (f0, f1), rad = soft_layer(img, theme, pal, kind)
            # lever 1: ink2 moves away from the backdrop, bounded (light down to 0.34, dark up to 0.88)
            at_floor = tone(a, pal, f0, f1, 0)
            l2, d2, bound = pal['ink2L'], (-1 if theme == 'light' else 1), (0.34 if theme == 'light' else 0.88)
            ink2 = pal['ink2']
            if LEVER:
                while worst(at_floor, ink2) < 4.6 and (l2 - bound) * d2 < 0:
                    l2 = round(l2 + d2 * 0.005, 3); ink2 = q8(oklch(l2, min(.03, .6 * pal['cs']) if theme == 'light' else min(.02, .4 * pal['cs']), hue))
            inks = [pal['ink'], ink2]
            # lever 2: overlay uplift
            u = solve_uplift(a, pal, f0, f1, inks)
            toned = tone(a, pal, f0, f1, u)
            # bilinear upscale to the phone (what the GPU draws), check the margin is not used up
            up = q8(upscale(toned, int(W_DP * DENS) // 2, int(H_DP * DENS) // 2))
            r[f'{theme}_{kind}'] = {
                'uplift': round(u, 3), 'binds': bool(u > f0),
                'ink_worst': round(worst(toned, pal['ink']), 2), 'ink2_worst': round(worst(toned, ink2), 2),
                'ink2_worst_drawn': round(worst(up, ink2), 2),
                'ink2_at_floor': round(worst(tone(a, pal, f0, f1, 0), pal['ink2']), 2),
                'box_r': rad, 'ink2_L': l2, 'ink2_L_base': pal['ink2L'],
            }
            if kind == 'room': room_soft = toned; room_ink2 = ink2
            else: home_soft = toned; home_ink2 = ink2
        # room top at device px (E geometry), title block 0.64..0.86 of 360 dp
        top_h = int(360 * DENS); top_w = int(W_DP * DENS)
        sharp = cover(img, top_w, top_h, focus_y=0.35)
        soft_up = upscale(room_soft, top_w, int(H_DP * DENS))[:top_h]
        end = 0.76 if theme == 'light' else 0.80
        comp = room_top_composite(sharp, soft_up, pal, theme, end)
        pal = dict(pal, ink2=room_ink2)
        zone = comp[int(0.64 * top_h):int(0.86 * top_h), int(20 * DENS):int((W_DP - 20) * DENS)]
        ink_w, ink2_w = worst(zone, pal['ink']), worst(zone, pal['ink2'])
        solved_end = end
        while worst(room_top_composite(sharp, soft_up, pal, theme, solved_end)[int(0.64 * top_h):int(0.86 * top_h), int(20 * DENS):int((W_DP - 20) * DENS)], pal['ink2']) < 4.6 and solved_end < 1:
            solved_end = round(solved_end + 0.01, 2)
        # status bar strip 0..32 dp: which icon polarity holds 3:1 without scrim
        strip = sharp[:int(32 * DENS)]
        yl, yd = Y(np.array([1, 1, 1.])), Y(np.array([0.1, 0.1, 0.1]))
        light_ok = float(ratio(yl, Y(strip).max())); dark_ok = float(ratio(yd, Y(strip).min()))
        r[f'{theme}_room_top'] = {'ink_worst': round(ink_w, 2), 'ink2_worst': round(ink2_w, 2), 'ramp_end_solved': solved_end,
                                  'status_light_icons': round(light_ok, 2), 'status_dark_icons': round(dark_ok, 2)}
        # visual: room screen (top composite + soft below) and Home soft, at 1 dp = 1 px
        room = upscale(room_soft, W_DP, H_DP)
        comp_dp = np.asarray(Image.fromarray((room_top_composite(sharp, soft_up, pal, theme, solved_end) * 255).round().astype(np.uint8)).resize((W_DP, 360), Image.LANCZOS), float) / 255
        room[:360] = comp_dp
        room[int(0.70 * 360):int(0.70 * 360) + 22, 20:220] = pal['ink']
        room[int(0.80 * 360):int(0.80 * 360) + 10, 20:160] = pal['ink2']
        room[420:520, 20:200] = pal['panel']; room[420:520, 212:392] = pal['panel']
        room[392:400, 20:120] = pal['ink2']
        home = upscale(home_soft, W_DP, H_DP)
        home[60:70, 20:140] = home_ink2; home[84:100, 20:300] = pal['ink']
        home[140:240, 20:200] = pal['panel']; home[140:240, 212:392] = pal['panel']
        panels += [home, np.ones((H_DP, 6, 3)) * 0.5, room, np.ones((H_DP, 6, 3)) * 0.5]
    # room card 300 x 236 dp, text zone bottom 30 %, at device px for the solve
    cw, ch = int(300 * DENS), int(236 * DENS)
    card = cover(img, cw, ch)
    s = solve_card_scrim(card, 0.70)
    r['card_scrim_bottom_alpha'] = round(s, 3)
    t = np.linspace(0, 1, ch)[:, None, None]
    card_comp = q8(card * (1 - s * scrim_profile(t)))
    card_dp = np.asarray(Image.fromarray((card_comp * 255).round().astype(np.uint8)).resize((300, 236), Image.LANCZOS), float) / 255
    card_dp[170:190, 20:170] = 0.98; card_dp[200:208, 20:130] = 0.98
    col = np.ones((H_DP, 300, 3)) * 0.5; col[40:276] = card_dp
    panels.append(col)
    Image.fromarray((np.concatenate(panels, 1) * 255).round().astype(np.uint8)).save(os.path.join(OUT, 'local', f.rsplit('.', 1)[0] + '.jpg'), quality=88)
    report['photos'][f] = r
    print(f, json.dumps(r))

# travelling-name crossover (challenge 3)
yw, yi = float(Y(q8(oklch(.985, 0, 0)))), float(Y(q8(oklch(.20, 0, 0))))
report['name_crossover_ratio'] = round(math.sqrt((yw + .05) / (yi + .05)), 3)
json.dump(report, open(os.path.join(OUT, 'report.json'), 'w'), indent=1)
print('crossover', report['name_crossover_ratio'])
g = report['generated']
print('generated min ink wall', min(v['ink_wall_min'] for v in g.values()), 'ink2 wall', min(v['ink2_wall_min'] for v in g.values()), 'outline wall', min(v['outline_wall_min'] for v in g.values()), 'ink card', min(v['ink_card_face'] for v in g.values()))
for k, v in g.items(): print(k, v)
